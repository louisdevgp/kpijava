package com.example.paxapi.auth.service;

/** Identifiants invalides ou compte inactif -> HTTP 401. */
public class InvalidCredentialsException extends RuntimeException {
  public InvalidCredentialsException() {
    super("Invalid credentials");
  }
}
