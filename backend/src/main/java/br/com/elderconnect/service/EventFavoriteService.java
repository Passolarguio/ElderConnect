package br.com.elderconnect.service;

import br.com.elderconnect.dto.EventIdsResponse;
import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import br.com.elderconnect.repository.EventFavoriteRepository;
import br.com.elderconnect.repository.EventRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventFavoriteService {
    private final EventFavoriteRepository favorites;
    private final EventRepository events;

    public EventFavoriteService(EventFavoriteRepository favorites, EventRepository events) {
        this.favorites = favorites;
        this.events = events;
    }

    /** Retorna true apenas se um novo favorito foi criado. */
    @Transactional
    public boolean add(User user, UUID eventId) {
        requireParticipant(user);
        // Nao permitir favoritos de eventos inexistentes ou cancelados.
        if (events.findByIdAndStatus(eventId, "PUBLISHED").isEmpty()) {
            throw new ApiException(HttpStatus.NOT_FOUND, "EVENT_NOT_FOUND", "Evento nao encontrado.");
        }
        return favorites.insertIfAbsent(UUID.randomUUID(), user.getId(), eventId) == 1;
    }

    /** Remover duas vezes nao causa erro e nunca altera favoritos de outro usuario. */
    @Transactional
    public void remove(User user, UUID eventId) {
        requireParticipant(user);
        favorites.removeByUserAndEvent(user.getId(), eventId);
    }

    @Transactional(readOnly = true)
    public EventIdsResponse mine(User user) {
        requireParticipant(user);
        return new EventIdsResponse(favorites.findEventIdsByUser(user.getId()));
    }

    private static void requireParticipant(User user) {
        if (user == null)
            throw new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHORIZED", "Entre na sua conta para continuar.");
        if (user.getRole() != Role.USER)
            throw new ApiException(HttpStatus.FORBIDDEN, "USER_REQUIRED", "Favoritos disponiveis apenas para participantes.");
    }
}
