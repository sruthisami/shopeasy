package com.shopeasy.userservice.config;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import com.shopeasy.userservice.service.TokenBlacklistService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;

import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;

@Configuration
public class JwtConfig {

    // HS256 key built from app.jwt.secret in application.yml (min 32 characters)
    @Bean
    public SecretKey jwtSecretKey(@Value("${app.jwt.secret}") String secret) {
        return new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    // Signs new tokens at login
    @Bean
    public JwtEncoder jwtEncoder(SecretKey key) {
        return new NimbusJwtEncoder(new ImmutableSecret<>(key));
    }

    // Checks every incoming token: signature + expiry + not logged out / not revoked (Redis)
    @Bean
    public JwtDecoder jwtDecoder(SecretKey key, TokenBlacklistService blacklist) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder.withSecretKey(key)
                .macAlgorithm(MacAlgorithm.HS256)
                .build();

        // Two Redis checks: this token was logged out (jti), or all the user's tokens were revoked (tv claim)
        OAuth2TokenValidator<Jwt> notRevoked = jwt -> {
            Object tv = jwt.getClaims().get("tv");
            Long version = tv instanceof Number n ? n.longValue() : 0L;
            boolean revoked = blacklist.isBlacklisted(jwt.getId())
                    || blacklist.isRevokedForUser(jwt.getSubject(), version);
            return revoked
                    ? OAuth2TokenValidatorResult.failure(new OAuth2Error("invalid_token", "Token has been revoked", null))
                    : OAuth2TokenValidatorResult.success();
        };

        decoder.setJwtValidator(new DelegatingOAuth2TokenValidator<>(JwtValidators.createDefault(), notRevoked));
        return decoder;
    }
}