package br.com.elderconnect.dto;
import java.time.Instant;
import java.util.UUID;
/** Dados minimos para o organizador. Nao expor email ou dados de perfil. */
public record EventAttendeeResponse(UUID userId, String name, Instant registeredAt) {}
