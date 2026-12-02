package br.com.elderconnect.dto;

/** Apenas para o cliente nativo: nunca usar o refreshToken em telas ou logs. */
public record MobileAuthResponse(String token, String refreshToken, UserResponse user) { }
