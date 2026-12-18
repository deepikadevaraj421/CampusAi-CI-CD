package com.campusone.security;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.campusone.entity.Role;
import com.campusone.entity.User;
import org.junit.jupiter.api.Test;

class JwtServiceTest {

    private static final String TEST_SECRET = "TestOnlySecretKeyForUnitTestsAtLeast32Chars!";

    @Test
    void rejectsBlankOrShortSecret() {
        assertThrows(IllegalStateException.class, () -> new JwtService("", 60000L, 120000L));
        assertThrows(IllegalStateException.class, () -> new JwtService("too-short", 60000L, 120000L));
    }

    @Test
    void generatesAndValidatesAccessAndRefreshTokens() {
        JwtService jwtService = new JwtService(TEST_SECRET, 60000L, 120000L);
        User user = User.builder()
                .id(42L)
                .email("arun.k2024aiml@sece.ac.in")
                .role(Role.STUDENT)
                .build();

        String access = jwtService.generateAccessToken(user);
        String refresh = jwtService.generateRefreshToken(user);

        assertTrue(jwtService.isValid(access));
        assertEquals("arun.k2024aiml@sece.ac.in", jwtService.getSubject(access));
        assertFalse(jwtService.isRefreshToken(access));

        assertTrue(jwtService.isValid(refresh));
        assertTrue(jwtService.isRefreshToken(refresh));
        assertEquals("arun.k2024aiml@sece.ac.in", jwtService.getSubject(refresh));
    }
}
