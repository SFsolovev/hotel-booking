package com.example.booking.security;

import com.example.booking.dto.TokenResponse;
import com.example.booking.entity.User;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;

@Service
public class TokenService {

    private static final String ISSUER = "booking-service";
    private static final Duration INTERNAL_TTL = Duration.ofMinutes(5);

    private final JwtEncoder encoder;
    private final Duration ttl;

    public TokenService(JwtEncoder encoder, @Value("${security.jwt.ttl:PT1H}") Duration ttl) {
        this.encoder = encoder;
        this.ttl = ttl;
    }

    /** Токен пользователя (срок — 1 час). */
    public TokenResponse issue(User user) {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(user.getUsername())
                .issuedAt(now)
                .expiresAt(now.plus(ttl))
                .claim("uid", user.getId())
                .claim("role", user.getRole().name())
                .build();
        return new TokenResponse(encode(claims), "Bearer", ttl.toSeconds());
    }

    /** Короткоживущий сервисный токен с ролью INTERNAL для вызовов Hotel Service. */
    public String internalToken() {
        Instant now = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(ISSUER)
                .subject(ISSUER)
                .issuedAt(now)
                .expiresAt(now.plus(INTERNAL_TTL))
                .claim("role", "INTERNAL")
                .build();
        return encode(claims);
    }

    private String encode(JwtClaimsSet claims) {
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }
}