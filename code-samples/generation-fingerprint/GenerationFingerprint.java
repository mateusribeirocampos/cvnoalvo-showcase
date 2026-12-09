package com.cvnoalvo.application.model;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * Cache-key identity for an LLM-backed CV generation. Every input that can
 * change the generated output must be part of this fingerprint — otherwise
 * a stale cached result could be served after the user edits their profile,
 * the prompt version changes, or the model is swapped.
 */
public record GenerationFingerprint(
        Long userId,
        Long baseProfileId,
        int baseProfileVersion,
        String baseProfileContentHash,
        String jobDescriptionHash,
        String matchAssessmentHash,
        String targetPlatform,
        String promptVersion,
        String modelName
) {

    public static GenerationFingerprint from(
            ObjectMapper objectMapper,
            Long userId,
            Long baseProfileId,
            int baseProfileVersion,
            Object baseProfileContent,
            String normalizedJobDescription,
            String normalizedTargetPlatform,
            String promptVersion,
            String modelName,
            Object matchAssessment
    ) {
        return new GenerationFingerprint(
                userId,
                baseProfileId,
                baseProfileVersion,
                hashJson(objectMapper, baseProfileContent),
                hashText(normalizedJobDescription),
                matchAssessment == null ? "none" : hashJson(objectMapper, matchAssessment),
                normalizedTargetPlatform,
                promptVersion,
                modelName
        );
    }

    public String value() {
        return "cv_gen:%d:%d:v%d:%s:%s:%s:%s:%s:%s".formatted(
                userId,
                baseProfileId,
                baseProfileVersion,
                baseProfileContentHash,
                jobDescriptionHash,
                matchAssessmentHash,
                targetPlatform,
                promptVersion,
                modelName
        );
    }

    public static String hashText(String value) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is not available", exception);
        }
    }

    private static String hashJson(ObjectMapper objectMapper, Object value) {
        try {
            ObjectMapper orderedMapper = objectMapper.copy()
                    .configure(SerializationFeature.ORDER_MAP_ENTRIES_BY_KEYS, true);
            return hashText(orderedMapper.writeValueAsString(value));
        } catch (JsonProcessingException exception) {
            throw new IllegalStateException("Failed to serialize base profile content for fingerprint", exception);
        }
    }
}
