package com.smartcampus.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET = "SmartCampusTestSecretKeyForUnitTestsOnly20262027ENSAMILSI4000000";
    private static final String OTHER_SECRET = "AnotherCompletelyDifferentSecretKeyForTestingInvalidSignature2026";

    private final UserDetails userDetails = User.builder()
            .username("admin@smartcampus.ma")
            .password("encoded-password")
            .authorities("ROLE_ADMIN")
            .build();

    @Test
    void generateTokenAndValidateSuccess() {
        JwtService jwtService = new JwtService(SECRET, 3600_000L);

        String token = jwtService.generateToken(Map.of("role", "ADMIN"), userDetails);

        assertThat(token).isNotBlank();
        assertThat(jwtService.extractUsername(token)).isEqualTo("admin@smartcampus.ma");
        String roleClaim = jwtService.extractClaim(token, claims -> claims.get("role", String.class));
        assertThat(roleClaim).isEqualTo("ADMIN");
        assertThat(jwtService.isTokenExpired(token)).isFalse();
        assertThat(jwtService.isTokenValid(token, userDetails)).isTrue();
    }

    @Test
    void isTokenValidReturnsFalseForDifferentUser() {
        JwtService jwtService = new JwtService(SECRET, 3600_000L);
        String token = jwtService.generateToken(userDetails);

        UserDetails otherUser = User.builder()
                .username("etudiant@smartcampus.ma")
                .password("encoded-password")
                .authorities("ROLE_ETUDIANT")
                .build();

        assertThat(jwtService.isTokenValid(token, otherUser)).isFalse();
    }

    @Test
    void isTokenValidReturnsFalseWhenExpired() {
        JwtService expiredJwtService = new JwtService(SECRET, -1000L);
        String expiredToken = expiredJwtService.generateToken(userDetails);

        assertThat(expiredJwtService.isTokenExpired(expiredToken)).isTrue();
        assertThat(expiredJwtService.isTokenValid(expiredToken, userDetails)).isFalse();
    }

    @Test
    void isTokenValidReturnsFalseForMalformedOrTamperedToken() {
        JwtService jwtService = new JwtService(SECRET, 3600_000L);
        JwtService otherKeyService = new JwtService(OTHER_SECRET, 3600_000L);

        String foreignToken = otherKeyService.generateToken(userDetails);

        assertThat(jwtService.isTokenValid("not-a-jwt-token", userDetails)).isFalse();
        assertThat(jwtService.isTokenValid(foreignToken, userDetails)).isFalse();
    }
}
