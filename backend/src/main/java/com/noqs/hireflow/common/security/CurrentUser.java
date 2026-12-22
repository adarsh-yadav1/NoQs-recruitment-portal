package com.noqs.hireflow.common.security;

import java.util.UUID;

/**
 * Authenticated caller identity extracted from the verified JWT.
 */
public record CurrentUser(UUID id, UserRole role) {

    public boolean isAdmin() {
        return role == UserRole.ADMIN;
    }

    public boolean isInterviewer() {
        return role == UserRole.INTERVIEWER;
    }

    public boolean isCandidate() {
        return role == UserRole.CANDIDATE;
    }
}
