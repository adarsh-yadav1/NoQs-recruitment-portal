package com.noqs.hireflow.common.security;

import com.noqs.hireflow.common.exception.ApiException;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.stereotype.Component;

/**
 * Resolves the current user ID and role from a Spring Security {@link Authentication}.
 * Works both before and after Adarsh wires a custom {@code JwtAuthenticationConverter}
 * in {@code SecurityConfig} by inspecting the JWT {@code role} claim as well as authorities.
 */
@Component
public class CurrentUserResolver {

    public CurrentUser resolve(Authentication authentication) {
        if (authentication == null || !authentication.isAuthenticated()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Authentication is required");
        }

        UUID userId = extractUserId(authentication);
        UserRole role = extractRole(authentication);
        return new CurrentUser(userId, role);
    }

    public CurrentUser requireRole(Authentication authentication, UserRole... allowed) {
        CurrentUser user = resolve(authentication);
        for (UserRole role : allowed) {
            if (user.role() == role) {
                return user;
            }
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "You do not have permission to perform this action");
    }

    private UUID extractUserId(Authentication authentication) {
        String subject = null;
        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            Jwt jwt = jwtAuth.getToken();
            subject = jwt.getSubject();
            if (subject == null || subject.isBlank()) {
                subject = jwt.getClaimAsString("userId");
            }
        } else if (authentication.getPrincipal() instanceof Jwt jwt) {
            subject = jwt.getSubject();
            if (subject == null || subject.isBlank()) {
                subject = jwt.getClaimAsString("userId");
            }
        } else {
            subject = authentication.getName();
        }

        if (subject == null || subject.isBlank()) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "User identifier missing in token");
        }
        try {
            return UUID.fromString(subject.trim());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Invalid user identifier in token");
        }
    }

    private UserRole extractRole(Authentication authentication) {
        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            UserRole fromJwt = roleFromJwt(jwtAuth.getToken());
            if (fromJwt != null) {
                return fromJwt;
            }
        } else if (authentication.getPrincipal() instanceof Jwt jwt) {
            UserRole fromJwt = roleFromJwt(jwt);
            if (fromJwt != null) {
                return fromJwt;
            }
        }

        for (GrantedAuthority authority : authentication.getAuthorities()) {
            String value = authority.getAuthority();
            if (value == null) {
                continue;
            }
            String upper = value.toUpperCase();
            if (upper.startsWith("ROLE_") || upper.equals("ADMIN") || upper.equals("INTERVIEWER")
                    || upper.equals("CANDIDATE") || upper.equals("HR")) {
                try {
                    return UserRole.parse(upper);
                } catch (IllegalArgumentException ignored) {
                    // Continue scanning remaining authorities.
                }
            }
        }

        throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "User role is missing or invalid");
    }

    private UserRole roleFromJwt(Jwt jwt) {
        String roleClaim = jwt.getClaimAsString("role");
        if (roleClaim != null && !roleClaim.isBlank()) {
            try {
                return UserRole.parse(roleClaim);
            } catch (IllegalArgumentException ex) {
                throw new ApiException(HttpStatus.FORBIDDEN, "FORBIDDEN", "Invalid role claim in token");
            }
        }
        return null;
    }
}
