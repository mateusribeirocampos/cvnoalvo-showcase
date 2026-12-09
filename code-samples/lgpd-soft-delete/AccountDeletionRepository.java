package com.example.cvapp.repositories;

// NOTE FOR THIS SHOWCASE: table and column names are placeholders, not the
// real production schema. The deletion pattern and the reasoning in the
// comments are real.

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.Instant;

@Repository
class AccountDeletionRepository {

    private final JdbcTemplate jdbcTemplate;

    AccountDeletionRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /**
     * Soft-deletes an account and minimizes personal data across every table
     * that references it. Each table gets its own explicit statement — see
     * the package README for why this isn't collapsed into one generic method.
     */
    public boolean softDeleteAccount(Long userId, Instant deletedAt) {
        int updatedUsers = anonymizeUser(userId, deletedAt);
        if (updatedUsers == 0) {
            return false;
        }

        revokeSessions(userId, deletedAt);
        softDeleteBaseProfiles(userId, deletedAt);
        softDeleteGenerations(userId, deletedAt);
        softDeleteGeneratedArtifacts(userId, deletedAt);
        softDeleteAssessments(userId, deletedAt);
        return true;
    }

    private int anonymizeUser(Long userId, Instant deletedAt) {
        return jdbcTemplate.update(
                """
                        UPDATE app_user
                        SET deleted_at = COALESCE(deleted_at, ?),
                            updated_at = ?,
                            email_encrypted = ?,
                            display_name_encrypted = NULL,
                            email_hash = ?,
                            password_hash = ?,
                            -- Federated identity id is a personal identifier and sits under a
                            -- unique index: clearing it anonymizes the row AND lets the same
                            -- person sign up again with the same provider after deletion.
                            federated_identity_id = NULL,
                            email_verified = FALSE,
                            locked_until = NULL
                        WHERE id = ?
                          AND deleted_at IS NULL
                        """,
                ts(deletedAt),
                ts(deletedAt),
                new byte[0],
                "deleted:%d:%d".formatted(userId, deletedAt.toEpochMilli()),
                "deleted-account:%d".formatted(userId),
                userId
        );
    }

    private void revokeSessions(Long userId, Instant deletedAt) {
        jdbcTemplate.update(
                """
                        UPDATE refresh_token
                        SET revoked_at = ?
                        WHERE user_id = ?
                          AND revoked_at IS NULL
                        """,
                ts(deletedAt),
                userId
        );
    }

    private void softDeleteBaseProfiles(Long userId, Instant deletedAt) {
        jdbcTemplate.update(
                """
                        UPDATE base_profile
                        SET deleted_at = COALESCE(deleted_at, ?),
                            updated_at = ?,
                            label = 'Deleted profile',
                            content = '{}'::jsonb
                        WHERE user_id = ?
                          AND deleted_at IS NULL
                        """,
                ts(deletedAt),
                ts(deletedAt),
                userId
        );
    }

    private void softDeleteGenerations(Long userId, Instant deletedAt) {
        jdbcTemplate.update(
                """
                        UPDATE generation
                        SET deleted_at = COALESCE(deleted_at, ?),
                            updated_at = ?,
                            job_description = NULL,
                            result_content = NULL,
                            gap_analysis = NULL,
                            error_message = NULL,
                            storage_key = NULL
                        WHERE user_id = ?
                          AND deleted_at IS NULL
                        """,
                ts(deletedAt),
                ts(deletedAt),
                userId
        );
    }

    private void softDeleteGeneratedArtifacts(Long userId, Instant deletedAt) {
        jdbcTemplate.update(
                """
                        UPDATE generation_artifact
                        SET deleted_at = COALESCE(deleted_at, ?),
                            metadata = NULL,
                            storage_key = NULL
                        WHERE user_id = ?
                          AND deleted_at IS NULL
                        """,
                ts(deletedAt),
                userId
        );
    }

    private void softDeleteAssessments(Long userId, Instant deletedAt) {
        // job_description and assessment are NOT NULL, so minimize them to empty
        // placeholders rather than NULL. Soft-delete already drops them from every
        // read path (which filters deleted_at IS NULL); minimizing the payload here
        // ensures no personal data survives even for a token issued just before deletion.
        jdbcTemplate.update(
                """
                        UPDATE match_assessment
                        SET deleted_at = COALESCE(deleted_at, ?),
                            updated_at = ?,
                            job_description = '',
                            assessment = '{}'::jsonb,
                            company_name = NULL
                        WHERE user_id = ?
                          AND deleted_at IS NULL
                        """,
                ts(deletedAt),
                ts(deletedAt),
                userId
        );
    }

    private static Timestamp ts(Instant instant) {
        return Timestamp.from(instant);
    }
}
