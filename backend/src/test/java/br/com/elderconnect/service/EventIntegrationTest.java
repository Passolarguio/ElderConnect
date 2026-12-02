package br.com.elderconnect.service;

import br.com.elderconnect.dto.CreateEventRequest;
import br.com.elderconnect.dto.RegisterRequest;
import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.Role;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/** Teste no PostgreSQL REAL, executado somente com DB_PASSWORD; rollback no final. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("postgres")
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".+")
@Transactional
class EventIntegrationTest {
    @Autowired RegistrationService registration;
    @Autowired EventService events;

    @Test
    void publicaENavegaEventoRealComUUIDEPermissao() {
        String unique = UUID.randomUUID().toString();
        var organizer = registration.register(new RegisterRequest(
                "Organizadora Teste", "org-event-" + unique + "@example.test",
                "SenhaTeste123!", Role.ORGANIZER));
        var participant = registration.register(new RegisterRequest(
                "Participante Teste", "user-event-" + unique + "@example.test",
                "SenhaTeste123!", Role.USER));

        var request = new CreateEventRequest("Oficina de artesanato", "Aprender a pintar com os amigos.",
                "arte", Instant.now().plus(7, ChronoUnit.DAYS), "Aracaju", "Centro", "SE",
                "Rua das Flores, 100", 30, new BigDecimal("25.00"), "", null);

        var created = events.publish(organizer, request);
        assertNotNull(created.id());
        assertEquals(organizer.getId(), created.organizerId());
        assertEquals("arte", created.categoryId());
        assertEquals(created.id(), events.findPublished(created.id()).id());
        assertTrue(events.listPublished().stream().anyMatch(event -> event.id().equals(created.id())));
        assertThrows(ApiException.class, () -> events.publish(participant, request));
    }
}
