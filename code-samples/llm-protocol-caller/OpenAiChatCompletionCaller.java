package com.cvnoalvo.infrastructure.llm;

// NOTE: this excerpt depends on a handful of small project-internal types
// (LlmChatRequest, LlmChatMessage, LlmUsageRecorder, LlmBudgetGuard, the
// LlmClient* exceptions) that aren't included here for brevity — it
// illustrates the pattern, not a drop-in compilable unit.

import com.cvnoalvo.application.port.out.LlmChatMessage;
import com.cvnoalvo.application.port.out.LlmChatRequest;
import com.cvnoalvo.application.port.out.LlmTokenUsage;
import com.cvnoalvo.domain.model.LlmOperationType;
import com.cvnoalvo.services.exceptions.LlmClientException;
import com.cvnoalvo.services.exceptions.LlmClientTimeoutException;
import com.cvnoalvo.services.exceptions.LlmClientTokenLimitExceededException;
import com.cvnoalvo.services.exceptions.LlmClientUpstreamException;
import com.cvnoalvo.services.llm.LlmBudgetGuard;
import com.cvnoalvo.services.llm.LlmUsageRecorder;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatusCode;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

/**
 * Single home for the OpenAI-compatible chat-completions protocol: budget check,
 * request serialization (messages + strict json_schema response format), retry with
 * exponential backoff, token-limit detection, upstream error mapping, response
 * envelope parsing and usage recording.
 *
 * Provider pluggability: any OpenAI-compatible endpoint is a pure configuration
 * change (base-url, model, api-key). A different wire protocol means one new
 * caller class behind the same application ports — never N copies per operation.
 * See docs/llm-provider-abstraction.md.
 */
public class OpenAiChatCompletionCaller {

    private static final Logger log = LoggerFactory.getLogger(OpenAiChatCompletionCaller.class);
    private static final String CHAT_COMPLETIONS_PATH = "/chat/completions";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final int maxAttempts;
    private final Duration initialBackoff;
    private final LlmUsageRecorder usageRecorder;
    private final LlmBudgetGuard budgetGuard;

    public OpenAiChatCompletionCaller(
            RestClient restClient,
            ObjectMapper objectMapper,
            int maxAttempts,
            Duration initialBackoff,
            LlmUsageRecorder usageRecorder,
            LlmBudgetGuard budgetGuard
    ) {
        this.restClient = restClient;
        this.objectMapper = objectMapper;
        this.maxAttempts = Math.max(1, maxAttempts);
        this.initialBackoff = initialBackoff;
        this.usageRecorder = usageRecorder;
        this.budgetGuard = budgetGuard;
    }

    public <T> LlmCallResult<T> call(
            LlmChatRequest request,
            LlmOperationType operationType,
            LlmContentParser<T> contentParser
    ) {
        if (budgetGuard != null) budgetGuard.check();
        String requestBody = serializeRequest(request);
        long startTime = System.currentTimeMillis();

        LlmClientException lastTransientFailure = null;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                return executeOnce(request, requestBody, operationType, contentParser, startTime);
            } catch (LlmClientException exception) {
                if (!isRetryable(exception) || attempt == maxAttempts) {
                    recordFailure(request.userId(), operationType, request.modelName(), exception, elapsedMillis(startTime));
                    throw exception;
                }
                lastTransientFailure = exception;
                sleepBackoff(attempt);
                log.warn("OpenAI {} request failed on attempt {}/{} — retrying. Cause: {}",
                        operationType, attempt, maxAttempts, exception.getMessage());
            }
        }

        LlmClientException finalFailure = lastTransientFailure != null ? lastTransientFailure
                : new LlmClientException("OpenAI request failed after exhausting retries");
        recordFailure(request.userId(), operationType, request.modelName(), finalFailure, elapsedMillis(startTime));
        throw finalFailure;
    }

    private <T> LlmCallResult<T> executeOnce(
            LlmChatRequest request,
            String requestBody,
            LlmOperationType operationType,
            LlmContentParser<T> contentParser,
            long startTime
    ) {
        try {
            String responseBody = restClient.post()
                    .uri(CHAT_COMPLETIONS_PATH)
                    .body(requestBody)
                    .exchange((httpRequest, response) -> handleHttpResponse(response.getStatusCode(), responseBody(response)));

            LlmCallResult<T> result = parseSuccessResponse(request, responseBody, contentParser);
            recordSuccess(request.userId(), operationType, result.model(), result.tokenUsage(), elapsedMillis(startTime));
            return result;
        } catch (ResourceAccessException exception) {
            throw new LlmClientTimeoutException("OpenAI request timed out", exception);
        }
    }

    private String handleHttpResponse(HttpStatusCode statusCode, String responseBody) {
        if (statusCode.is2xxSuccessful()) {
            return responseBody;
        }

        if (isTokenLimitError(statusCode, responseBody)) {
            throw new LlmClientTokenLimitExceededException(
                    "OpenAI request exceeded the configured token or context limit"
            );
        }

        throw new LlmClientUpstreamException(buildUpstreamErrorMessage(statusCode, responseBody), statusCode.value());
    }

    private <T> LlmCallResult<T> parseSuccessResponse(
            LlmChatRequest request,
            String responseBody,
            LlmContentParser<T> contentParser
    ) {
        try {
            JsonNode root = objectMapper.readTree(responseBody);
            JsonNode firstChoice = root.path("choices").path(0);
            String finishReason = firstChoice.path("finish_reason").asText();

            if ("length".equals(finishReason)) {
                throw new LlmClientTokenLimitExceededException(
                        "OpenAI response was truncated because the completion hit a token limit"
                );
            }

            String content = firstChoice.path("message").path("content").asText(null);
            if (content == null || content.isBlank()) {
                throw new LlmClientException("OpenAI response did not contain structured JSON content");
            }

            JsonNode usageNode = root.path("usage");
            return new LlmCallResult<>(
                    contentParser.parse(content),
                    root.path("model").asText(request.modelName()),
                    new LlmTokenUsage(
                            usageNode.path("prompt_tokens").asInt(),
                            usageNode.path("completion_tokens").asInt(),
                            usageNode.path("total_tokens").asInt()
                    )
            );
        } catch (JsonProcessingException exception) {
            throw new LlmClientException("Failed to parse OpenAI response payload", exception);
        }
    }

    private boolean isRetryable(LlmClientException exception) {
        if (exception instanceof LlmClientTimeoutException) {
            return true;
        }
        return exception instanceof LlmClientUpstreamException upstream && upstream.isRetryable();
    }

    private void sleepBackoff(int attemptNumber) {
        long delayMillis = initialBackoff.toMillis() * (1L << (attemptNumber - 1));
        try {
            Thread.sleep(delayMillis);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new LlmClientException("OpenAI retry interrupted", e);
        }
    }

    private boolean isTokenLimitError(HttpStatusCode statusCode, String responseBody) {
        if (!statusCode.is4xxClientError()) {
            return false;
        }

        try {
            JsonNode errorNode = objectMapper.readTree(responseBody).path("error");
            String code = errorNode.path("code").asText("");
            String message = errorNode.path("message").asText("");

            return "context_length_exceeded".equals(code)
                    || "max_tokens".equals(code)
                    || message.toLowerCase().contains("maximum context length")
                    || message.toLowerCase().contains("max tokens");
        } catch (JsonProcessingException exception) {
            return false;
        }
    }

    private String buildUpstreamErrorMessage(HttpStatusCode statusCode, String responseBody) {
        try {
            JsonNode errorNode = objectMapper.readTree(responseBody).path("error");
            String message = errorNode.path("message").asText();
            if (!message.isBlank()) {
                return "OpenAI request failed with status " + statusCode.value() + ": " + message;
            }
        } catch (JsonProcessingException ignored) {
            // Fall back to a generic message if the upstream body is not JSON.
        }

        return "OpenAI request failed with status " + statusCode.value();
    }

    private String serializeRequest(LlmChatRequest request) {
        try {
            return objectMapper.writeValueAsString(buildChatCompletionsRequest(request));
        } catch (JsonProcessingException exception) {
            throw new LlmClientException("Failed to serialize OpenAI request payload", exception);
        }
    }

    private ObjectNode buildChatCompletionsRequest(LlmChatRequest request) {
        ObjectNode root = objectMapper.createObjectNode();
        root.put("model", request.modelName());
        root.put("temperature", request.temperature());
        root.put("max_completion_tokens", request.maxCompletionTokens());
        root.set("messages", buildMessages(request));
        root.set("response_format", buildResponseFormat(request));
        return root;
    }

    private ArrayNode buildMessages(LlmChatRequest request) {
        ArrayNode messages = objectMapper.createArrayNode();
        for (LlmChatMessage message : request.messages()) {
            ObjectNode node = objectMapper.createObjectNode();
            node.put("role", message.role());
            node.put("content", message.content());
            messages.add(node);
        }
        return messages;
    }

    private ObjectNode buildResponseFormat(LlmChatRequest request) {
        ObjectNode responseFormat = objectMapper.createObjectNode();
        responseFormat.put("type", "json_schema");

        ObjectNode jsonSchema = responseFormat.putObject("json_schema");
        jsonSchema.put("name", request.responseSchemaName());
        jsonSchema.put("strict", true);
        jsonSchema.set("schema", request.responseSchema());

        return responseFormat;
    }

    private void recordSuccess(Long userId, LlmOperationType operationType, String model, LlmTokenUsage usage, long durationMs) {
        if (usageRecorder != null) {
            usageRecorder.recordSuccess(userId, operationType, model, usage, durationMs);
        }
    }

    private void recordFailure(Long userId, LlmOperationType operationType, String model, Exception exception, long durationMs) {
        if (usageRecorder != null) {
            usageRecorder.recordFailure(userId, operationType, model, exception.getClass().getSimpleName(), durationMs);
        }
    }

    private static long elapsedMillis(long startTime) {
        return System.currentTimeMillis() - startTime;
    }

    private String responseBody(org.springframework.http.client.ClientHttpResponse response) {
        try {
            return new String(response.getBody().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            // Body may be closed/unavailable for error responses in some HTTP clients;
            // return empty string so handleHttpResponse can still produce the correct exception.
            return "";
        }
    }
}
