package com.noqs.hireflow.common.security;

/**
 * Mirrors {@code users.role} in PostgreSQL schema.
 */
public enum UserRole {
    ADMIN,
    INTERVIEWER,
    CANDIDATE;

    public static UserRole parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Role is missing");
        }
        String normalized = raw.trim().toUpperCase();
        if (normalized.startsWith("ROLE_")) {
            normalized = normalized.substring(5);
        }
        if ("HR".equals(normalized)) {
            return ADMIN;
        }
        return UserRole.valueOf(normalized);
    }
}
