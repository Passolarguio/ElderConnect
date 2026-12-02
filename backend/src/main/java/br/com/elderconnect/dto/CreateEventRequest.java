package br.com.elderconnect.dto;

import java.math.BigDecimal;
import java.time.Instant;

/** Nunca aceita organizerId/organizerName: o servidor identifica o autor pelo JWT. */
public record CreateEventRequest(
        String title,
        String description,
        String categoryId,
        Instant startsAt,
        String city,
        String neighborhood,
        String state,
        String address,
        Integer capacity,
        BigDecimal price,
        String image,
        String status // enviado pelo formulario Web; sempre ignorado no service
) {}
