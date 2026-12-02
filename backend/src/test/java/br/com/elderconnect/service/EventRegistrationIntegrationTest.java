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
import org.springframework.http.HttpStatus;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("postgres")
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".+")
@Transactional // rollback de usuarios, evento e inscricoes de teste
class EventRegistrationIntegrationTest {
    @Autowired RegistrationService accountRegistration;
    @Autowired EventRegistrationService registrations;
    @Autowired EventService events;

    @Test void controlaVagaDuplicidadeCancelamentoEListaPrivada() {
        String stamp = UUID.randomUUID().toString();
        var organizer = accountRegistration.register(new RegisterRequest("Organizadora Teste",
                "org-h-"+stamp+"@example.test", "SenhaTeste123!", Role.ORGANIZER));
        var stranger = accountRegistration.register(new RegisterRequest("Outro Organizador",
                "org2-h-"+stamp+"@example.test", "SenhaTeste123!", Role.ORGANIZER));
        var first = accountRegistration.register(new RegisterRequest("Participante Um",
                "user1-h-"+stamp+"@example.test", "SenhaTeste123!", Role.USER));
        var second = accountRegistration.register(new RegisterRequest("Participante Dois",
                "user2-h-"+stamp+"@example.test", "SenhaTeste123!", Role.USER));
        var event = events.publish(organizer, new CreateEventRequest("Oficina 03H de artesanato",
                "Encontro para aprender artesanato na comunidade.", "arte",
                Instant.now().plus(10, ChronoUnit.DAYS), "Aracaju", "Centro", "SE",
                "Rua Exemplo, 100", 1, BigDecimal.ZERO, "", null));

        assertEquals(0, events.findPublished(event.id()).registeredCount());
        registrations.join(first, event.id());
        assertEquals(1, events.findPublished(event.id()).registeredCount());
        assertEquals(1, registrations.mine(first).eventIds().size());
        assertEquals("Participante Um", registrations.attendees(organizer, event.id()).getFirst().name());
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(ApiException.class, () -> registrations.join(first, event.id())).getStatus());
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(ApiException.class, () -> registrations.join(second, event.id())).getStatus());
        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ApiException.class, () -> registrations.join(organizer, event.id())).getStatus());
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ApiException.class, () -> registrations.attendees(stranger, event.id())).getStatus());
        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ApiException.class, () -> registrations.attendees(first, event.id())).getStatus());

        registrations.cancel(first, event.id());
        assertEquals(0, events.findPublished(event.id()).registeredCount());
        assertTrue(registrations.mine(first).eventIds().isEmpty());
        assertTrue(registrations.attendees(organizer, event.id()).isEmpty());
        registrations.join(second, event.id());
        assertEquals(1, events.findPublished(event.id()).registeredCount());
        assertEquals(HttpStatus.CONFLICT,
                assertThrows(ApiException.class, () -> registrations.join(first, event.id())).getStatus());
        registrations.cancel(second, event.id());
        registrations.join(first, event.id()); // reinscricao de registro CANCELLED
        assertEquals(1, events.findPublished(event.id()).registeredCount());
    }
}
