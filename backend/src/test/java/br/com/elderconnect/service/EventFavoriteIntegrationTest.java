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
@EnabledIfEnvironmentVariable(named="DB_PASSWORD", matches=".+")
@Transactional // rollback dos registros ficticios da validacao
class EventFavoriteIntegrationTest {
    @Autowired RegistrationService accounts;
    @Autowired EventService events;
    @Autowired EventFavoriteService favorites;

    @Test void salvarListarRemoverEImpedirFavoritosDeOutraConta() {
        String suffix = UUID.randomUUID().toString();
        var organizer = accounts.register(new RegisterRequest("Organizador Teste",
                "org-fav-" + suffix + "@example.test", "SenhaTeste123!", Role.ORGANIZER));
        var user = accounts.register(new RegisterRequest("Participante Teste",
                "user-fav-" + suffix + "@example.test", "SenhaTeste123!", Role.USER));
        var other = accounts.register(new RegisterRequest("Outra Participante",
                "other-fav-" + suffix + "@example.test", "SenhaTeste123!", Role.USER));
        var event = events.publish(organizer, new CreateEventRequest(
                "Oficina de jardinagem 03I", "Uma oficina sobre hortas comunitarias.", "jardinagem",
                Instant.now().plus(10, ChronoUnit.DAYS), "Aracaju", "Centro", "SE",
                "Rua de Exemplo, 100", 20, BigDecimal.ZERO, "", null));

        assertTrue(favorites.mine(user).eventIds().isEmpty());
        assertTrue(favorites.add(user, event.id()));
        assertFalse(favorites.add(user, event.id())); // sem duplicidade
        assertEquals(1, favorites.mine(user).eventIds().size());
        assertEquals(event.id(), favorites.mine(user).eventIds().getFirst());
        assertTrue(favorites.mine(other).eventIds().isEmpty());
        assertEquals(HttpStatus.FORBIDDEN,
                assertThrows(ApiException.class, () -> favorites.add(organizer, event.id())).getStatus());
        assertEquals(HttpStatus.NOT_FOUND,
                assertThrows(ApiException.class, () -> favorites.add(user, UUID.randomUUID())).getStatus());
        favorites.remove(user, event.id());
        favorites.remove(user, event.id()); // idempotente
        assertTrue(favorites.mine(user).eventIds().isEmpty());
    }
}
