package br.com.elderconnect.service;

import br.com.elderconnect.dto.EventResponse;
import br.com.elderconnect.dto.MlPredictionRequest;
import br.com.elderconnect.dto.MlPredictionResponse;
import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import br.com.elderconnect.service.ml.MlGateway;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class RecommendationServiceTest {
    EventService events = mock(EventService.class);
    MlGateway ml = mock(MlGateway.class);
    RecommendationService service = new RecommendationService(events, ml);

    User person(Role role) {
        User u = new User("Pessoa Teste", "pessoa@example.test", "hash", role);
        u.setCity("Aracaju");
        u.getInterests().add("arte");
        return u;
    }
    EventResponse event(UUID id, String category, String city) {
        return new EventResponse(id, UUID.randomUUID(), "Organizador", "Oficina de arte",
                "Evento para conhecer pessoas", category,
                Instant.now().plus(5, ChronoUnit.DAYS), city, "Centro", "SE", "Rua de Teste 100",
                null, null, 10, 1, BigDecimal.ZERO, "", "PUBLISHED");
    }

    @Test void somenteParticipantePodePedirSugestoes() {
        assertThrows(ApiException.class, () -> service.recommend(person(Role.ORGANIZER)));
        assertThrows(ApiException.class, () -> service.recommend(null));
        verifyNoInteractions(events, ml);
    }

    @Test void rankingOrdenaEValidaIdsConformeBanco() {
        UUID first=UUID.randomUUID(), second=UUID.randomUUID();
        when(events.listPublished()).thenReturn(List.of(event(first,"arte","Aracaju"), event(second,"danca","Lagarto")));
        when(ml.predict(any(MlPredictionRequest.class))).thenAnswer(invocation -> {
            MlPredictionRequest req = invocation.getArgument(0);
            assertEquals(2, req.candidateEvents().size());
            assertNull(req.candidateEvents().getFirst().distanceKm());
            assertEquals("Aracaju", req.city());
            return new MlPredictionResponse("synthetic-logreg-v0", List.of(
                    new MlPredictionResponse.Score(second.toString(), .15),
                    new MlPredictionResponse.Score(first.toString(), .86)));
        });
        var response = service.recommend(person(Role.USER));
        assertEquals("synthetic-logreg-v0", response.modelVersion());
        assertEquals(first, response.items().getFirst().event().id());
        assertEquals(.86, response.items().getFirst().score(), 1e-9);
        assertTrue(response.items().getFirst().reason().contains("interesses"));
    }

    @Test void modeloDesligadoNaoDerrubaEventos() {
        when(events.listPublished()).thenReturn(List.of(event(UUID.randomUUID(),"arte","Aracaju")));
        when(ml.predict(any())).thenThrow(new IllegalStateException("Python desligado"));
        var result = service.recommend(person(Role.USER));
        assertEquals("unavailable", result.modelVersion());
        assertTrue(result.items().isEmpty());
    }

    @Test void idsInventadosOuProbabilidadesInvalidasSaoDescartados() {
        when(events.listPublished()).thenReturn(List.of(event(UUID.randomUUID(),"arte","Aracaju")));
        when(ml.predict(any())).thenReturn(new MlPredictionResponse("v1", List.of(
                new MlPredictionResponse.Score(UUID.randomUUID().toString(), .9))));
        assertTrue(service.recommend(person(Role.USER)).items().isEmpty());
        when(ml.predict(any())).thenReturn(new MlPredictionResponse("v1", List.of(
                new MlPredictionResponse.Score("abc", 1.4))));
        assertEquals("unavailable", service.recommend(person(Role.USER)).modelVersion());
    }

    @Test void eventoSemVagasNaoVaiParaOModelo() {
        var full = event(UUID.randomUUID(),"arte","Aracaju");
        full = new EventResponse(full.id(), full.organizerId(), full.organizerName(),
                full.title(), full.description(), full.categoryId(), full.startsAt(),
                full.city(), full.neighborhood(), full.state(), full.address(),
                null, null, 1, 1, BigDecimal.ZERO, "", "PUBLISHED");
        when(events.listPublished()).thenReturn(List.of(full));
        assertEquals("no-candidates", service.recommend(person(Role.USER)).modelVersion());
        verifyNoInteractions(ml);
    }
}
