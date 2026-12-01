package br.com.elderconnect.dto;

/** Campos editaveis. Id, email e role nunca sao alterados por esta rota. */
public record ProfileUpdateRequest(
        String name, Integer age, String city, String state,
        Double latitude, Double longitude, String avatarUrl) {}
