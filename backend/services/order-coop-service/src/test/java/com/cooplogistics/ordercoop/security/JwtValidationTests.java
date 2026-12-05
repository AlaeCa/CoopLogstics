package com.cooplogistics.ordercoop.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtValidators;

import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class JwtValidationTests {
    private Jwt token(String issuer, List<String> audience, Instant expiration) {
        return Jwt.withTokenValue("test-token").header("alg", "RS256")
                .issuer(issuer).subject("subject-123").audience(audience)
                .issuedAt(Instant.now().minusSeconds(900)).expiresAt(expiration).build();
    }

    @Test void acceptsOnlyTheConfiguredAudience() {
        AudienceValidator validator = new AudienceValidator("order-coop-api");
        assertThat(validator.validate(token("http://issuer.test", List.of("order-coop-api"), Instant.now().plusSeconds(300))))
                .isEqualTo(OAuth2TokenValidatorResult.success());
        assertThat(validator.validate(token("http://issuer.test", List.of("another-api"), Instant.now().plusSeconds(300))).hasErrors())
                .isTrue();
    }

    @Test void validatesIssuerAndExpiration() {
        var validator = JwtValidators.createDefaultWithIssuer("http://issuer.test");
        assertThat(validator.validate(token("http://wrong-issuer.test", List.of("order-coop-api"), Instant.now().plusSeconds(300))).hasErrors())
                .isTrue();
        assertThat(validator.validate(token("http://issuer.test", List.of("order-coop-api"), Instant.now().minusSeconds(600))).hasErrors())
                .isTrue();
    }
}
