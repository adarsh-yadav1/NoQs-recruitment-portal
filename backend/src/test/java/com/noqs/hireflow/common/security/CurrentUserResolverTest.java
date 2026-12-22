package com.noqs.hireflow.common.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.noqs.hireflow.common.exception.ApiException;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;

class CurrentUserResolverTest {

    private final CurrentUserResolver resolver = new CurrentUserResolver();

    @Test
    void resolvesUserIdAndRoleFromJwtClaim() {
        UUID id = UUID.randomUUID();
        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "HS256")
                .subject(id.toString())
                .claim("role", "INTERVIEWER")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        CurrentUser user = resolver.resolve(new JwtAuthenticationToken(jwt, List.of()));

        assertThat(user.id()).isEqualTo(id);
        assertThat(user.role()).isEqualTo(UserRole.INTERVIEWER);
    }

    @Test
    void mapsHrAliasAndRolePrefixToAdmin() {
        UUID id = UUID.randomUUID();
        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "HS256")
                .subject(id.toString())
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        JwtAuthenticationToken auth = new JwtAuthenticationToken(
                jwt, List.of(new SimpleGrantedAuthority("ROLE_HR")));

        CurrentUser user = resolver.requireRole(auth, UserRole.ADMIN);

        assertThat(user.isAdmin()).isTrue();
    }

    @Test
    void rejectsDisallowedRoleWithForbidden() {
        UUID id = UUID.randomUUID();
        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "HS256")
                .subject(id.toString())
                .claim("role", "CANDIDATE")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();
        JwtAuthenticationToken auth = new JwtAuthenticationToken(jwt, List.of());

        assertThatThrownBy(() -> resolver.requireRole(auth, UserRole.ADMIN))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status()).isEqualTo(HttpStatus.FORBIDDEN));
    }

    @Test
    void rejectsInvalidSubjectUuidWithUnauthorized() {
        Jwt jwt = Jwt.withTokenValue("tok")
                .header("alg", "HS256")
                .subject("not-a-uuid")
                .claim("role", "CANDIDATE")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(3600))
                .build();

        assertThatThrownBy(() -> resolver.resolve(new JwtAuthenticationToken(jwt, List.of())))
                .isInstanceOf(ApiException.class)
                .satisfies(ex -> assertThat(((ApiException) ex).status()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
