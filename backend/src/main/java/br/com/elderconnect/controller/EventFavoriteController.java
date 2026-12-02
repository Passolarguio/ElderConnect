package br.com.elderconnect.controller;

import br.com.elderconnect.dto.EventIdsResponse;
import br.com.elderconnect.model.User;
import br.com.elderconnect.service.EventFavoriteService;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users/me/favorites")
public class EventFavoriteController {
    private final EventFavoriteService favorites;

    public EventFavoriteController(EventFavoriteService favorites) {this.favorites = favorites;}

    @GetMapping
    public EventIdsResponse mine(@AuthenticationPrincipal User user) {
        return favorites.mine(user);
    }

    @PostMapping("/{eventId}")
    public ResponseEntity<Void> add(@AuthenticationPrincipal User user, @PathVariable UUID eventId) {
        boolean created = favorites.add(user, eventId);
        return ResponseEntity.status(created ? HttpStatus.CREATED : HttpStatus.OK).build();
    }

    @DeleteMapping("/{eventId}")
    public ResponseEntity<Void> remove(@AuthenticationPrincipal User user, @PathVariable UUID eventId) {
        favorites.remove(user, eventId);
        return ResponseEntity.noContent().build();
    }
}
