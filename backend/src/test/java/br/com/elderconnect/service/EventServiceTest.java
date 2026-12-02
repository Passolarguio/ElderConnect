package br.com.elderconnect.service;

import br.com.elderconnect.dto.CreateEventRequest;
import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.Event;
import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import br.com.elderconnect.repository.CategoryRepository;
import br.com.elderconnect.repository.EventRepository;
import br.com.elderconnect.repository.EventRegistrationRepository;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EventServiceTest {
    EventRepository repository = mock(EventRepository.class);
    CategoryRepository categories = mock(CategoryRepository.class);
    EventRegistrationRepository registrations = mock(EventRegistrationRepository.class);
    EventService service = new EventService(repository, categories, registrations);

    User person(Role role) {
        User user = new User("Organizador Teste", "org@example.test", "hash", role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    CreateEventRequest request() {
        return new CreateEventRequest("Oficina de jardinagem", "Encontro para aprender e conversar.",
                "jardinagem", Instant.now().plus(10, ChronoUnit.DAYS), "Aracaju", "Centro", "SE",
                "Rua das Flores, 100", 20, new BigDecimal("0.00"), "", "PUBLISHED");
    }

    @Test
    void organizadorPublicaEventoSemConfiarEmIdsDoCliente() {
        User organizer = person(Role.ORGANIZER);
        when(categories.existsById("jardinagem")).thenReturn(true);
        when(repository.saveAndFlush(any(Event.class))).thenAnswer(answer -> {
            Event event = answer.getArgument(0);
            ReflectionTestUtils.setField(event, "id", UUID.randomUUID());
            return event;
        });
        var result = service.publish(organizer, request());
        assertEquals(organizer.getId(), result.organizerId());
        assertEquals("Organizador Teste", result.organizerName());
        assertEquals("PUBLISHED", result.status());
        assertEquals(0, result.registeredCount());
        assertEquals(new BigDecimal("0.00"), result.price());
        verify(repository).saveAndFlush(any(Event.class));
    }

    @Test
    void participanteNaoPodePublicarNemSeCategoriaForValida() {
        var error = assertThrows(ApiException.class, () -> service.publish(person(Role.USER), request()));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatus());
        verifyNoInteractions(categories, repository);
    }

    @Test
    void rejeitaEventoAntigoCategoriaDesconhecidaEVagasInvalidas() {
        User organizer = person(Role.ORGANIZER);
        var invalidDate = new CreateEventRequest("Passeio cultural", "Encontro para conhecer a cidade.",
                "cultura", Instant.now().minus(1, ChronoUnit.DAYS), "Aracaju", "Centro", "SE",
                "Rua Central, 100", 20, BigDecimal.ZERO, "", null);
        when(categories.existsById("cultura")).thenReturn(true);
        assertEquals(HttpStatus.BAD_REQUEST,
                assertThrows(ApiException.class, () -> service.publish(organizer, invalidDate)).getStatus());
        var badCapacity = new CreateEventRequest("Passeio cultural", "Encontro para conhecer a cidade.",
                "cultura", Instant.now().plus(1, ChronoUnit.DAYS), "Aracaju", "Centro", "SE",
                "Rua Central, 100", 0, BigDecimal.ZERO, "", null);
        assertThrows(ApiException.class, () -> service.publish(organizer, badCapacity));
        when(categories.existsById("jardinagem")).thenReturn(false);
        assertThrows(ApiException.class, () -> service.publish(organizer, request()));
        verifyNoInteractions(repository);
    }

    @Test
    void retornaEventosPublicadosE404ParaEventoInexistente() {
        when(repository.findByStatusAndStartsAtAfterOrderByStartsAtAsc(eq("PUBLISHED"), any(Instant.class)))
                .thenReturn(List.of());
        assertEquals(List.of(), service.listPublished());
        when(repository.findByIdAndStatus(any(UUID.class), eq("PUBLISHED"))).thenReturn(Optional.empty());
        var error = assertThrows(ApiException.class, () -> service.findPublished(UUID.randomUUID()));
        assertEquals(HttpStatus.NOT_FOUND, error.getStatus());
    }
}
