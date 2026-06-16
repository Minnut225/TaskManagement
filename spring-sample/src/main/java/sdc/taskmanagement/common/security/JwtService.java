package sdc.taskmanagement.common.security;

import io.jsonwebtoken.*;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Service;

import java.security.Key;
import java.util.Date;
import java.util.Map;
import java.util.UUID;

@Service
public class JwtService {

    private final JwtProperties jwtProperties;

    public JwtService(JwtProperties jwtProperties) {
        this.jwtProperties = jwtProperties;
    }

    /* ===== CREATE TOKEN ===== */
    public String generateToken(String username, String role, UUID id) {
        return buildToken(username, role, id, jwtProperties.getAccess().getExpiresIn());
    }

    public String generateRefreshToken(String username, String role, UUID id) {
        return buildToken(username, role, id, jwtProperties.getRefresh().getExpiresIn());
    }

    private String buildToken(String username, String role, UUID id, long exp) {
        return Jwts.builder()
                .setSubject(username)
                .addClaims(Map.of(
                        "role", role,
                        "id", id
                ))
                .setIssuedAt(new Date())
                .setExpiration(new Date(System.currentTimeMillis() + exp))
                .signWith(getSignKey(), SignatureAlgorithm.HS256)
                .compact();
    }

    /* ===== PARSE TOKEN ===== */
    public String extractUsername(String token) {
        return getClaims(token).getSubject();
    }

    public UUID extractId(String token) {
        Object idClaim = getClaims(token).get("id");
        if (idClaim == null) {
            return null;
        }
        return UUID.fromString(idClaim.toString());
    }

    public String extractRole(String token) {
        return getClaims(token).get("role", String.class);
    }

    public boolean isTokenValid(String token, String username) {
        return username.equals(extractUsername(token)) && !isExpired(token);
    }

    private boolean isExpired(String token) {
        return getClaims(token).getExpiration().before(new Date());
    }

    private Claims getClaims(String token) {
        return Jwts.parserBuilder()
                .setSigningKey(getSignKey())
                .build()
                .parseClaimsJws(token)
                .getBody();
    }

    private Key getSignKey() {
        return Keys.hmacShaKeyFor(jwtProperties.getAccess().getSecret().getBytes());
    }
}
