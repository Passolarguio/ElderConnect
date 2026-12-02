package br.com.elderconnect.service;

import br.com.elderconnect.dto.EventAttendeeResponse;
import br.com.elderconnect.dto.EventIdsResponse;
import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.Event;
import br.com.elderconnect.model.EventRegistration;
import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import br.com.elderconnect.repository.EventRegistrationRepository;
import br.com.elderconnect.repository.EventRepository;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventRegistrationService {
    private static final String ACTIVE = "ACTIVE";
    private final EventRepository events;
    private final EventRegistrationRepository registrations;

    public EventRegistrationService(EventRepository events, EventRegistrationRepository registrations) {
        this.events = events;
        this.registrations = registrations;
    }

    /**
     * Travar a linha do evento antes de contar vagas serializa inscricoes concorrentes.
     * Tambem trava no cancelamento para manter a verificacao de capacidade coerente.
     */
    @Transactional
    public void join(User user, UUID eventId) {
        requireRole(user, Role.USER, "Somente participantes podem se inscrever.");
        Event event = lockedEvent(eventId);
        if (!"PUBLISHED".equals(event.getStatus()) || !event.getStartsAt().isAfter(Instant.now()))
            throw new ApiException(HttpStatus.CONFLICT, "EVENT_CLOSED", "Este evento nao aceita mais inscricoes.");
        var existing = registrations.findByUser_IdAndEvent_Id(user.getId(), eventId);
        if (existing.isPresent() && ACTIVE.equals(existing.get().getStatus()))
            throw new ApiException(HttpStatus.CONFLICT, "ALREADY_REGISTERED", "Voce ja esta inscrito neste evento.");
        long count = registrations.countByEvent_IdAndStatus(eventId, ACTIVE);
        if (count >= event.getCapacity())
            throw new ApiException(HttpStatus.CONFLICT, "EVENT_FULL", "As vagas para este evento acabaram.");
        if (existing.isPresent()) {
            existing.get().activate();
            registrations.saveAndFlush(existing.get());
        } else {
            registrations.saveAndFlush(new EventRegistration(user, event));
        }
    }

    @Transactional
    public void cancel(User user, UUID eventId) {
        requireRole(user, Role.USER, "Somente participantes podem cancelar inscricoes.");
        lockedEvent(eventId);
        EventRegistration registration = registrations.findByUser_IdAndEvent_Id(user.getId(), eventId)
                .filter(r -> ACTIVE.equals(r.getStatus()))
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "REGISTRATION_NOT_FOUND",
                        "Voce nao possui inscricao ativa neste evento."));
        registration.cancel();
        registrations.saveAndFlush(registration);
    }

    @Transactional(readOnly = true)
    public EventIdsResponse mine(User user) {
        requireRole(user, Role.USER, "Esta lista e exclusiva dos participantes.");
        return new EventIdsResponse(registrations.findByUser_IdAndStatus(user.getId(), ACTIVE)
                .stream().map(r -> r.getEvent().getId()).toList());
    }

    @Transactional(readOnly = true)
    public List<EventAttendeeResponse> attendees(User user, UUID eventId) {
        requireRole(user, Role.ORGANIZER, "Somente organizadores podem consultar participantes.");
        Event event = events.findById(eventId).orElseThrow(EventRegistrationService::notFound);
        // Oculta de outros organizadores ate mesmo a existencia de inscricoes.
        if (!event.getOrganizer().getId().equals(user.getId())) throw notFound();
        return registrations.findByEvent_IdAndStatusOrderByCreatedAtAsc(eventId, ACTIVE)
                .stream().map(r -> new EventAttendeeResponse(r.getUser().getId(),
                        r.getUser().getName(), r.getCreatedAt())).toList();
    }

    private Event lockedEvent(UUID id) {
        return events.lockById(id).orElseThrow(EventRegistrationService::notFound);
    }

    private static ApiException notFound() {
        return new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Evento nao encontrado.");
    }

    private static void requireRole(User user, Role role, String message) {
        if (user == null) throw new ApiException(HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED", "Entre na sua conta para continuar.");
        if (user.getRole() != role) throw new ApiException(HttpStatus.FORBIDDEN,
                "FORBIDDEN", message);
    }
}
