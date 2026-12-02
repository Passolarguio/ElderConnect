package br.com.elderconnect.dto;

/** Refresh token opaco enviado no corpo JSON pelo aplicativo nativo. */
public record MobileRefreshRequest(String refreshToken) { }
