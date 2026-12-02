package br.com.elderconnect.controller;

import br.com.elderconnect.dto.CreateEventRequest;
import br.com.elderconnect.dto.EventResponse;
import br.com.elderconnect.model.User;
import br.com.elderconnect.service.EventService;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/events")
public class EventController {
    private final EventService events;

    public EventController(EventService events) { this.events = events; }

    @GetMapping
    public List<EventResponse> list() { return events.listPublished(); }

    @GetMapping("/{id}")
    public EventResponse one(@PathVariable UUID id) { return events.findPublished(id); }

    @PostMapping
    public ResponseEntity<EventResponse> publish(
            @AuthenticationPrincipal User user,
            @RequestBody CreateEventRequest input) {
        return ResponseEntity.status(HttpStatus.CREATED).body(events.publish(user, input));
    }
}
