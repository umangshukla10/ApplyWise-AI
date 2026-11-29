package com.jobtracker.backend;

import com.jobtracker.backend.security.JwtService;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.MalformedJwtException;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private JwtService jwtService;
    private final String validSecret = "ApplyWiseAiSecretKeyMustBeAtLeast256BitsLongForHS256Security123!";

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret", validSecret);
        ReflectionTestUtils.setField(jwtService, "expiration", 3600000L); // 1 hour
        jwtService.init();
    }

    @Test
    @DisplayName("Should generate valid token and extract email correctly")
    void testGenerateAndValidateToken() {
        String email = "candidate@applywise.ai";
        String token = jwtService.generateToken(email);

        assertNotNull(token);
        assertFalse(token.isEmpty());

        String extractedEmail = jwtService.extractEmail(token);
        assertEquals(email, extractedEmail);
        assertTrue(jwtService.isTokenValid(token, email));
        assertFalse(jwtService.isTokenValid(token, "other@applywise.ai"));
    }

    @Test
    @DisplayName("Should detect expired token and throw ExpiredJwtException on extraction")
    void testExpiredToken() {
        JwtService shortLivedService = new JwtService();
        ReflectionTestUtils.setField(shortLivedService, "secret", validSecret);
        ReflectionTestUtils.setField(shortLivedService, "expiration", -1000L); // Expired 1 second ago
        shortLivedService.init();

        String expiredToken = shortLivedService.generateToken("expired@applywise.ai");

        assertThrows(ExpiredJwtException.class, () -> jwtService.extractEmail(expiredToken));
    }

    @Test
    @DisplayName("Should throw MalformedJwtException when token structure is invalid")
    void testMalformedToken() {
        String malformedToken = "invalid.token.payload";
        assertThrows(MalformedJwtException.class, () -> jwtService.extractEmail(malformedToken));
    }

    @Test
    @DisplayName("Should throw SignatureException when token is signed with a different key")
    void testInvalidSignature() {
        JwtService otherKeyService = new JwtService();
        ReflectionTestUtils.setField(otherKeyService, "secret", "DifferentSecretKeyMustAlsoBeAtLeast256BitsLongForTesting999!");
        ReflectionTestUtils.setField(otherKeyService, "expiration", 3600000L);
        otherKeyService.init();

        String tokenWithDifferentKey = otherKeyService.generateToken("candidate@applywise.ai");

        assertThrows(SignatureException.class, () -> jwtService.extractEmail(tokenWithDifferentKey));
    }

    @Test
    @DisplayName("Should fail startup initialization when secret is shorter than 256 bits (32 bytes)")
    void testSecretValidationTooShort() {
        JwtService insecureService = new JwtService();
        ReflectionTestUtils.setField(insecureService, "secret", "short-secret-key");
        ReflectionTestUtils.setField(insecureService, "expiration", 3600000L);

        IllegalStateException ex = assertThrows(IllegalStateException.class, insecureService::init);
        assertTrue(ex.getMessage().contains("at least 256 bits"));
    }

    @Test
    @DisplayName("Should fail startup initialization when secret is missing or empty")
    void testSecretValidationEmpty() {
        JwtService emptySecretService = new JwtService();
        ReflectionTestUtils.setField(emptySecretService, "secret", "   ");
        ReflectionTestUtils.setField(emptySecretService, "expiration", 3600000L);

        assertThrows(IllegalStateException.class, emptySecretService::init);
    }

    @Test
    @DisplayName("Should throw IllegalStateException if getSigningKey is called before initialization")
    void testGetSigningKeyUninitialized() {
        JwtService uninit = new JwtService();
        assertThrows(IllegalStateException.class, uninit::getSigningKey);
    }
}
