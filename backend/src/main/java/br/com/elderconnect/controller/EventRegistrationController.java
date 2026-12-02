package br.com.elderconnect.controller;

import br.com.elderconnect.dto.EventAttendeeResponse;
import br.com.elderconnect.dto.EventIdsResponse;
import br.com.elderconnect.model.User;
import br.com.elderconnect.service.EventRegistrationService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
public class EventRegistrationController {
    private final EventRegistrationService registrations;
    public EventRegistrationController(EventRegistrationService registrations) {
        this.registrations = registrations;
    }

    @PostMapping("/api/events/{id}/registrations")
    public ResponseEntity<Void> join(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        registrations.join(user, id);
        return ResponseEntity.status(HttpStatus.CREATED).build();
    }

    @DeleteMapping("/api/events/{id}/registrations/me")
    public ResponseEntity<Void> cancel(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        registrations.cancel(user, id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/api/users/me/registrations")
    public EventIdsResponse mine(@AuthenticationPrincipal User user) {return registrations.mine(user);}

    @GetMapping("/api/events/{id}/registrations")
    public List<EventAttendeeResponse> attendees(@AuthenticationPrincipal User user, @PathVariable UUID id) {
        return registrations.attendees(user, id);
    }
}
