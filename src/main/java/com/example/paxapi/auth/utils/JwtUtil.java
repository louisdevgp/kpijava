package com.example.paxapi.auth.utils;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import lombok.extern.slf4j.Slf4j;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Date;
import java.util.Map;

@Slf4j
public class JwtUtil {
  /** HS256 exige une clé d'au moins 256 bits. */
  private static final int MIN_KEY_BYTES = 32;

  private final SecretKey key;
  private final long ttlMillis;

  public JwtUtil(String secret, long ttlMillis) {
    byte[] raw = secret == null ? new byte[0] : secret.getBytes(StandardCharsets.UTF_8);
    if (raw.length < MIN_KEY_BYTES) {
      // Pas de clé par défaut connue : on génère une clé aléatoire.
      // Les tokens deviennent invalides à chaque redémarrage -> définir JWT_SECRET en prod.
      log.warn("auth.jwt.secret absent ou trop court (< {} octets) : clé JWT aléatoire générée. "
          + "Définissez JWT_SECRET pour des tokens stables entre redémarrages.", MIN_KEY_BYTES);
      raw = new byte[MIN_KEY_BYTES];
      new SecureRandom().nextBytes(raw);
    }
    this.key = Keys.hmacShaKeyFor(raw);
    this.ttlMillis = ttlMillis > 0 ? ttlMillis : 86_400_000L;
  }

  public String create(Map<String, Object> claims, String subject) {
    long now = System.currentTimeMillis();
    return Jwts.builder()
        .claims(claims)
        .subject(subject)
        .issuedAt(new Date(now))
        .expiration(new Date(now + ttlMillis))
        .signWith(key, Jwts.SIG.HS256)
        .compact();
  }

  public Map<String, Object> parse(String token) {
    return Jwts.parser()
        .verifyWith(key)
        .build()
        .parseSignedClaims(token)
        .getPayload();
  }
}
