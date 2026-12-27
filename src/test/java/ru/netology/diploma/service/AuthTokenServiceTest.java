package ru.netology.diploma.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class AuthTokenServiceTest {

    private AuthTokenService authTokenService;

    @BeforeEach
    void setUp() {
        authTokenService = new AuthTokenService();
    }

    @Test
    void createToken_shouldReturnNonNullToken() {
        String token = authTokenService.createToken("user1");

        assertNotNull(token);
        assertFalse(token.isBlank());
    }

    @Test
    void createToken_shouldBeUniqueForEachUser() {
        String token1 = authTokenService.createToken("user1");
        String token2 = authTokenService.createToken("user2");

        assertNotEquals(token1, token2);
    }

    @Test
    void createToken_shouldStoreLogin() {
        String token = authTokenService.createToken("testuser");

        String login = authTokenService.getLoginByToken(token);

        assertEquals("testuser", login);
    }

    @Test
    void isValidToken_shouldReturnTrueForValidToken() {
        String token = authTokenService.createToken("user1");

        assertTrue(authTokenService.isValidToken(token));
    }

    @Test
    void isValidToken_shouldReturnFalseForInvalidToken() {
        assertFalse(authTokenService.isValidToken("invalid-token"));
    }

    @Test
    void isValidToken_shouldReturnFalseForNullToken() {
        assertFalse(authTokenService.isValidToken(null));
    }

    @Test
    void revokeToken_shouldInvalidateToken() {
        String token = authTokenService.createToken("user1");

        authTokenService.revokeToken(token);

        assertFalse(authTokenService.isValidToken(token));
        assertNull(authTokenService.getLoginByToken(token));
    }

    @Test
    void revokeToken_shouldNotAffectOtherTokens() {
        String token1 = authTokenService.createToken("user1");
        String token2 = authTokenService.createToken("user2");

        authTokenService.revokeToken(token1);

        assertFalse(authTokenService.isValidToken(token1));
        assertTrue(authTokenService.isValidToken(token2));
    }
}
