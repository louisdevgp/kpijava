package com.example.paxapi.auth.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.web.cors.*;

import com.example.paxapi.config.AppCorsProperties;

import java.util.List;

@Configuration
@EnableWebSecurity
@EnableConfigurationProperties(AppCorsProperties.class)
public class SecurityConfig {

  private final AppCorsProperties corsProps;

  public SecurityConfig(AppCorsProperties corsProps) {
    this.corsProps = corsProps;
  }

  @Bean
  SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
    return http
        // API stateless
        .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        // CORS on
        .cors(Customizer.withDefaults())
        // CSRF off pour l'API
        .csrf(csrf -> csrf.ignoringRequestMatchers("/api/**").disable())
        // Règles d’accès
        .authorizeHttpRequests(auth -> auth
            .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
            .requestMatchers("/api/**").permitAll()     // << autoriser l'API pour la V1
            .anyRequest().permitAll()
        )
        // (facultatif) http basic activé mais inutile si tout est permitAll
        .httpBasic(Customizer.withDefaults())
        .build();
  }

  @Bean
  CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration cors = new CorsConfiguration();
    List<String> origins = corsProps.getAllowedOrigins();
    if (origins == null || origins.isEmpty()) {
      origins = List.of("*");
    }
    if (origins.stream().anyMatch(o -> o.contains("*"))) {
      cors.setAllowedOriginPatterns(origins);
    } else {
      cors.setAllowedOrigins(origins);
    }
    cors.setAllowedMethods(List.of("GET","POST","PUT","PATCH","DELETE","OPTIONS"));
    cors.setAllowedHeaders(List.of("*"));
    cors.setAllowCredentials(false);

    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", cors);
    return source;
  }
}
