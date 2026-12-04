package com.techlab.security;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;

import javax.crypto.SecretKey;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.techlab.model.Rol;

import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

/**
 * Genera y valida los tokens JWT. Cada token lleva el email del usuario (subject), su rol
 * y su vencimiento, y está firmado con HMAC-SHA usando el secreto de la configuración: si
 * alguien lo modifica, la firma deja de coincidir y el token se rechaza.
 */
@Service
public class JwtService {

    private static final int LARGO_MINIMO_SECRETO = 32;
    private static final String CLAIM_ROL = "rol";

    private final SecretKey clave;
    private final Duration duracion;

    public JwtService(@Value("${app.jwt.secreto}") String secreto,
            @Value("${app.jwt.expiracion}") Duration duracion) {
        byte[] bytes = secreto.getBytes(StandardCharsets.UTF_8);
        if (bytes.length < LARGO_MINIMO_SECRETO) {
            throw new IllegalStateException(
                    "app.jwt.secreto tiene que tener al menos " + LARGO_MINIMO_SECRETO + " caracteres");
        }
        this.clave = Keys.hmacShaKeyFor(bytes);
        this.duracion = duracion;
    }

    public TokenGenerado generar(String email, Rol rol) {
        Instant ahora = Instant.now();
        Instant vence = ahora.plus(duracion);
        String token = Jwts.builder()
                .subject(email)
                .claim(CLAIM_ROL, rol.name())
                .issuedAt(Date.from(ahora))
                .expiration(Date.from(vence))
                .signWith(clave)
                .compact();
        return new TokenGenerado(token, vence);
    }

    /**
     * Verifica la firma y el vencimiento del token y devuelve el email del usuario.
     *
     * @throws JwtException si el token está vencido, mal formado o tiene una firma inválida
     */
    public String validarYObtenerEmail(String token) {
        return Jwts.parser()
                .verifyWith(clave)
                .build()
                .parseSignedClaims(token)
                .getPayload()
                .getSubject();
    }

    public record TokenGenerado(String token, Instant vence) {
    }
}
