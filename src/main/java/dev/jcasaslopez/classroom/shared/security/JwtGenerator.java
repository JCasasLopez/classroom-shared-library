package dev.jcasaslopez.classroom.shared.security;

import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.List;

import javax.crypto.SecretKey;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;

public class JwtGenerator {

    private final SecretKey key;

    public JwtGenerator(String base64SecretKey) {
        this.key = Keys.hmacShaKeyFor(Base64.getDecoder().decode(base64SecretKey));
    }

    public String generate(int idUser, String email, List<String> roles, Duration timeToLive) {
        Instant now = Instant.now();

        return Jwts.builder()
                .subject(String.valueOf(idUser))
                .claim("roles", roles)
                .claim("email", email)
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plus(timeToLive)))
                .signWith(key, Jwts.SIG.HS256)
                .compact();
    }
}