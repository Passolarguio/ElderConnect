package br.com.elderconnect.dto;

import br.com.elderconnect.model.Event;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/** Contrato compativel com as telas Web/Mobile e docs/CONTRATO_API.md. */
public record EventResponse(
        UUID id,
        UUID organizerId,
        String organizerName,
        String title,
        String description,
        String categoryId,
        Instant startsAt,
        String city,
        String neighborhood,
        String state,
        String address,
        Double latitude,
        Double longitude,
        Integer capacity,
        int registeredCount,
        BigDecimal price,
        String image,
        String status
) {
    public static EventResponse from(Event event) {return from(event, 0);}

    public static EventResponse from(Event event, long activeRegistrations) {
        return new EventResponse(event.getId(), event.getOrganizer().getId(),
                event.getOrganizer().getName(), event.getTitle(), event.getDescription(),
                event.getCategoryId(), event.getStartsAt(), event.getCity(),
                event.getNeighborhood(), event.getState(), event.getAddress(),
                event.getLatitude(), event.getLongitude(), event.getCapacity(),
                Math.toIntExact(activeRegistrations), event.getPrice(), event.getImage() == null ? "" : event.getImage(),
                event.getStatus());
    }
}
