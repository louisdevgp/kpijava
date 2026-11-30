// src/main/java/com/example/paxapi/Bootstrap.java
package com.example.paxapi;

import com.example.paxapi.auth.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
@RequiredArgsConstructor
public class Bootstrap implements CommandLineRunner {
  private final AuthService authService;

  @Value("${auth.seed.email:ops@example.com}")
  private String seedEmail;

  @Value("${auth.seed.password:}")
  private String seedPassword;

  @Override public void run(String... args) {
    if (authService.createIfEmpty(seedEmail, seedPassword)) {
      log.info("Compte initial créé : {}", seedEmail);
    } else if (seedPassword == null || seedPassword.isBlank()) {
      log.debug("Pas de compte initial créé (table users non vide ou AUTH_SEED_PASSWORD non défini).");
    }
  }
}
