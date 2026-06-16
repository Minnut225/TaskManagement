package sdc.taskmanagement.common.security;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET = "my-super-secret-key-that-is-at-least-32-bytes-long-12345678";
    private static final String USERNAME = "testuser";
    private static final String ROLE = "ADMIN";
    private static final UUID USER_ID = UUID.randomUUID();

    private JwtService jwtService;
    private JwtProperties jwtProperties;

    @BeforeEach
    void setUp() {
        jwtProperties = new JwtProperties();
        JwtProperties.Access access = new JwtProperties.Access();
        access.setSecret(SECRET);
        access.setExpiresIn(3600000); // 1 hour
        jwtProperties.setAccess(access);

        JwtProperties.Refresh refresh = new JwtProperties.Refresh();
        refresh.setExpiresIn(86400000); // 24 hours
        jwtProperties.setRefresh(refresh);

        jwtService = new JwtService(jwtProperties);
    }

    @Test
    void generateToken_shouldReturnValidToken() {
        String token = jwtService.generateToken(USERNAME, ROLE, USER_ID);

        assertThat(token).isNotNull();
        assertThat(token.split("\\.")).hasSize(3);
    }

    @Test
    void generateRefreshToken_shouldReturnValidToken() {
        String token = jwtService.generateRefreshToken(USERNAME, ROLE, USER_ID);

        assertThat(token).isNotNull();
        assertThat(token.split("\\.")).hasSize(3);
    }

    @Test
    void extractUsername_shouldReturnSubject() {
        String token = jwtService.generateToken(USERNAME, ROLE, USER_ID);

        String extracted = jwtService.extractUsername(token);

        assertThat(extracted).isEqualTo(USERNAME);
    }

    @Test
    void extractRole_shouldReturnRoleClaim() {
        String token = jwtService.generateToken(USERNAME, ROLE, USER_ID);

        String extracted = jwtService.extractRole(token);

        assertThat(extracted).isEqualTo(ROLE);
    }

    @Test
    void extractId_shouldReturnId() {
        String token = jwtService.generateToken(USERNAME, ROLE, USER_ID);

        UUID extracted = jwtService.extractId(token);

        assertThat(extracted).isEqualTo(USER_ID);
    }

    @Test
    void isTokenValid_withValidToken_shouldReturnTrue() {
        String token = jwtService.generateToken(USERNAME, ROLE, USER_ID);

        boolean valid = jwtService.isTokenValid(token, USERNAME);

        assertThat(valid).isTrue();
    }

    @Test
    void isTokenValid_withWrongUsername_shouldReturnFalse() {
        String token = jwtService.generateToken(USERNAME, ROLE, USER_ID);

        boolean valid = jwtService.isTokenValid(token, "wronguser");

        assertThat(valid).isFalse();
    }

    @Test
    void extractUsername_fromRefreshToken_shouldReturnSubject() {
        String token = jwtService.generateRefreshToken(USERNAME, ROLE, USER_ID);

        String extracted = jwtService.extractUsername(token);

        assertThat(extracted).isEqualTo(USERNAME);
    }

    @Test
    void extractRole_fromRefreshToken_shouldReturnRole() {
        String token = jwtService.generateRefreshToken(USERNAME, ROLE, USER_ID);

        String extracted = jwtService.extractRole(token);

        assertThat(extracted).isEqualTo(ROLE);
    }

    @Test
    void extractId_fromRefreshToken_shouldReturnId() {
        String token = jwtService.generateRefreshToken(USERNAME, ROLE, USER_ID);

        UUID extracted = jwtService.extractId(token);

        assertThat(extracted).isEqualTo(USER_ID);
    }

    @Test
    void generateToken_andExtractAll_shouldBeConsistent() {
        String token = jwtService.generateToken(USERNAME, ROLE, USER_ID);

        assertThat(jwtService.extractUsername(token)).isEqualTo(USERNAME);
        assertThat(jwtService.extractRole(token)).isEqualTo(ROLE);
        assertThat(jwtService.extractId(token)).isEqualTo(USER_ID);
        assertThat(jwtService.isTokenValid(token, USERNAME)).isTrue();
    }

    @Test
    void generateToken_withDifferentRole_shouldExtractCorrectly() {
        String token = jwtService.generateToken("manager", "PROJECT_MANAGER", UUID.randomUUID());

        assertThat(jwtService.extractUsername(token)).isEqualTo("manager");
        assertThat(jwtService.extractRole(token)).isEqualTo("PROJECT_MANAGER");
    }

    @Test
    void isTokenValid_withExpiredToken_shouldThrowException() {
        // Create token with negative expiration (already expired)
        JwtProperties expiredProps = new JwtProperties();
        JwtProperties.Access access = new JwtProperties.Access();
        access.setSecret(SECRET);
        access.setExpiresIn(-60000);
        expiredProps.setAccess(access);

        JwtProperties.Refresh refresh = new JwtProperties.Refresh();
        refresh.setExpiresIn(86400000);
        expiredProps.setRefresh(refresh);

        JwtService expiredService = new JwtService(expiredProps);
        String token = expiredService.generateToken(USERNAME, ROLE, USER_ID);

        // isTokenValid calls extractUsername first, which throws for expired tokens
        org.junit.jupiter.api.Assertions.assertThrows(io.jsonwebtoken.ExpiredJwtException.class,
                () -> jwtService.isTokenValid(token, USERNAME));
    }

    @Test
    void extractUsername_withMalformedToken_shouldThrowException() {
        String malformedToken = "invalid.token.format";

        org.junit.jupiter.api.Assertions.assertThrows(Exception.class,
                () -> jwtService.extractUsername(malformedToken));
    }

    @Test
    void extractRole_withMalformedToken_shouldThrowException() {
        String malformedToken = "bad.token";

        org.junit.jupiter.api.Assertions.assertThrows(Exception.class,
                () -> jwtService.extractRole(malformedToken));
    }

    @Test
    void extractId_withMalformedToken_shouldThrowException() {
        String malformedToken = "not-a-jwt";

        org.junit.jupiter.api.Assertions.assertThrows(Exception.class,
                () -> jwtService.extractId(malformedToken));
    }
}
