package com.shopeasy.userservice.service;

import com.shopeasy.userservice.entity.Role;
import com.shopeasy.userservice.entity.User;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final TokenBlacklistService tokenBlacklistService;

    @Value("${app.jwt.access-token-minutes}")
    private long accessTokenMinutes;

    public String createAccessToken(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("shopeasy-user-service")
                .issuedAt(now)
                .expiresAt(now.plus(accessTokenMinutes, ChronoUnit.MINUTES))
                .subject(String.valueOf(user.getId()))               // who: user id
                .claim("email", user.getEmail())
                .claim("roles", user.getRoles().stream().map(Role::getName).toList())
                .claim("tv", tokenBlacklistService.currentVersion(user.getId()))   // token version (revoke-all)
                .id(UUID.randomUUID().toString())                    // jti: used for the logout blacklist
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long expiresInSeconds() {
        return accessTokenMinutes * 60;
    }
}
