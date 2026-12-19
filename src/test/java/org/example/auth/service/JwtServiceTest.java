package org.example.auth.service;

import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.util.Base64;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JwtServiceTest {

    @Test
    void issuesAndReadsSignedTokens() {
        byte[] key = new byte[32];
        new SecureRandom().nextBytes(key);
        JwtService jwtService = new JwtService(Base64.getEncoder().encodeToString(key), 3600);

        String token = jwtService.issueToken("customer@example.com");

        assertEquals("customer@example.com", jwtService.extractSubject(token));
        assertEquals(3600, jwtService.getExpirationSeconds());
    }
}
