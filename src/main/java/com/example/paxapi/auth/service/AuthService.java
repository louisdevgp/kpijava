// src/main/java/com/example/paxapi/auth/AuthService.java
package com.example.paxapi.auth.service;

import lombok.Builder;
import lombok.RequiredArgsConstructor;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import com.example.paxapi.auth.repository.UserAccountRepo;

import java.util.Map;

import com.example.paxapi.auth.domain.UserAccount;
import com.example.paxapi.auth.utils.JwtUtil;

@Service
@RequiredArgsConstructor
@Builder
public class AuthService {

    private final UserAccountRepo repo;
    private final BCryptPasswordEncoder encoder = new BCryptPasswordEncoder();
    private final JwtUtil jwt;


    public record LoginReq(String email, String password) {

    }

    public record LoginResp(String token, String email, String role) {

    }

    public LoginResp login(LoginReq req) {
        var user = repo.findByEmail(req.email())
                .orElseThrow(InvalidCredentialsException::new);
        if (!user.isActive() || !encoder.matches(req.password(), user.getPasswordHash())) {
            throw new InvalidCredentialsException();
        }

        String token = jwt.create(Map.of("role", user.getRole()), user.getEmail());
        return new LoginResp(token, user.getEmail(), user.getRole());
    }

    /**
     * Crée un premier compte si la table users est vide.
     * Le mot de passe vient de la config (AUTH_SEED_PASSWORD) : aucun mot de passe par défaut.
     * @return true si un compte a été créé
     */
    public boolean createIfEmpty(String email, String password) {
        if (repo.count() > 0) return false;
        if (password == null || password.isBlank()) return false;
        var u = UserAccount.builder()
                .email(email)
                .fullname("Operations Manager")
                .username(email.contains("@") ? email.substring(0, email.indexOf('@')) : email)
                .passwordHash(encoder.encode(password))
                .role("OPS_MANAGER")
                .isActive(true)
                .build();
        repo.save(u);
        return true;
    }
}
