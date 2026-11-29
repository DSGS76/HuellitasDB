package com.db.huellitasdb.utils.filters;

import com.db.huellitasdb.security.UsuarioPrincipal;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

/**
 * Genera y valida los tokens JWT firmados con HMAC-SHA256.
 *
 * app.jwt.key: clave secreta en Base64 (mínimo 32 bytes), leída de JWT_KEY en .env.
 * app.jwt.time: días de validez del token.
 *
 * El token lleva el correo como "subject" y, como datos informativos, el rol y el
 * id del adoptante o veterinario. La autorización no confía en esos datos: el
 * filtro vuelve a cargar la cuenta desde la base de datos en cada petición.
 */
@Component
@Slf4j
public class JwtUtils {

    private final SecretKey key;
    private final Duration validez;

    public JwtUtils(@Value("${app.jwt.key}") String secret, @Value("${app.jwt.time}") long dias) {
        if (secret == null || secret.isBlank()) {
            throw new IllegalStateException("Falta la variable JWT_KEY (clave Base64 de al menos 32 bytes) en .env");
        }
        byte[] keyBytes = Decoders.BASE64.decode(secret.trim());
        if (keyBytes.length < 32) {
            throw new IllegalStateException("JWT_KEY debe tener al menos 32 bytes (256 bits) en Base64");
        }
        this.key = Keys.hmacShaKeyFor(keyBytes);
        this.validez = Duration.ofDays(dias);
    }

    public String generateToken(UsuarioPrincipal usuario) {
        Instant ahora = Instant.now();
        return Jwts.builder()
                .subject(usuario.getUsername())
                .claim("rol", usuario.getRol())
                .claim("idAdoptante", usuario.getIdAdoptante())
                .claim("idVeterinario", usuario.getIdVeterinario())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(ahora.plus(validez)))
                .signWith(key)
                .compact();
    }

    /** Falso si la firma no coincide, el token está mal formado o ya expiró. */
    public boolean validateToken(String token) {
        try {
            getClaimsFromToken(token);
            return true;
        } catch (JwtException | IllegalArgumentException e) {
            log.debug("Token JWT rechazado: {}", e.getMessage());
            return false;
        }
    }

    public String getUsername(String token) {
        return getClaimsFromToken(token).getSubject();
    }

    public long getValidezSegundos() {
        return validez.toSeconds();
    }

    private Claims getClaimsFromToken(String token) {
        return Jwts.parser().verifyWith(key).build().parseSignedClaims(token).getPayload();
    }
}
