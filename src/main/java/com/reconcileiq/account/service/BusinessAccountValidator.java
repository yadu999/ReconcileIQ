
package com.reconcileiq.account.service;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
public class BusinessAccountValidator {

    private final JdbcTemplate jdbcTemplate;

    public BusinessAccountValidator(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public void requireExisting(UUID businessAccountId) {

        if (businessAccountId == null) {
            throw new IllegalArgumentException(
                    "Business account ID is required");
        }

        Boolean exists = jdbcTemplate.queryForObject(
                """
                SELECT EXISTS (
                    SELECT 1
                    FROM business_accounts
                    WHERE id = ?
                )
                """,
                Boolean.class,
                businessAccountId
        );

        if (!Boolean.TRUE.equals(exists)) {
            throw new IllegalArgumentException(
                    "Business account not found: " + businessAccountId);
        }
    }
}
