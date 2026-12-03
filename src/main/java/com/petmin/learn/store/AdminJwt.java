package com.petmin.learn.store;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Component;

@Component
class AdminJwt {
    private static final String ISSUER = "petmin-learn";
    private static final String AUDIENCE = "petmin-learn-admin-api";
    static final Duration LIFETIME = Duration.ofMinutes(15);

    private final JwtEncoder encoder;
    private final JwtDecoder decoder;

    AdminJwt(@Value("${petmin.admin.jwt-secret}") String configuredSecret, AdminUserRepository users) {
        var secret = new SecretKeySpec(secretBytes(configuredSecret), "HmacSHA256");
        encoder = new NimbusJwtEncoder(new ImmutableSecret<>(secret));
        var nimbus = NimbusJwtDecoder.withSecretKey(secret).macAlgorithm(MacAlgorithm.HS256).build();
        nimbus.setJwtValidator(new DelegatingOAuth2TokenValidator<>(
                new JwtIssuerValidator(ISSUER), new JwtTimestampValidator(Duration.ZERO),
                jwt -> validateAdmin(jwt, users)));
        decoder = nimbus;
    }

    String issue(String username) {
        var now = Instant.now();
        var claims = JwtClaimsSet.builder().issuer(ISSUER).subject(username).audience(List.of(AUDIENCE))
                .issuedAt(now).notBefore(now).expiresAt(now.plus(LIFETIME))
                .claim("roles", List.of("ADMIN")).build();
        return encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(), claims)).getTokenValue();
    }

    JwtDecoder decoder() {
        return decoder;
    }

    private static OAuth2TokenValidatorResult validateAdmin(Jwt jwt, AdminUserRepository users) {
        if (List.of(AUDIENCE).equals(jwt.getAudience()) && jwt.getExpiresAt() != null &&
                jwt.getSubject() != null && jwt.getSubject().matches("[A-Za-z0-9_.-]{3,40}") &&
                List.of("ADMIN").equals(jwt.getClaimAsStringList("roles")) &&
                users.findById(jwt.getSubject()).filter(user -> user.enabled() && user.role().equals("ADMIN")).isPresent()) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Token administrativo no válido.", null));
    }

    private static byte[] secretBytes(String configuredSecret) {
        if (configuredSecret.isBlank()) {
            var random = new byte[32];
            new SecureRandom().nextBytes(random);
            return random;
        }
        byte[] bytes = Base64.getDecoder().decode(configuredSecret);
        if (bytes.length < 32) {
            throw new IllegalArgumentException("PETMIN_ADMIN_JWT_SECRET debe contener al menos 32 bytes en Base64.");
        }
        return bytes;
    }
}
