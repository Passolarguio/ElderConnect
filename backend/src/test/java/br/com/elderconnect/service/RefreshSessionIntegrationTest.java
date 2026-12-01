package br.com.elderconnect.service;

import br.com.elderconnect.dto.RegisterRequest;
import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.Role;
import br.com.elderconnect.security.JwtService;
import jakarta.persistence.EntityManager;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

/** Banco PostgreSQL real. A transacao de teste sofre rollback ao terminar. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.MOCK)
@ActiveProfiles("postgres")
@EnabledIfEnvironmentVariable(named = "DB_PASSWORD", matches = ".+")
@Transactional
class RefreshSessionIntegrationTest {
    @Autowired RegistrationService registrations;
    @Autowired RefreshSessionService refresh;
    @Autowired JwtService jwt;
    @Autowired EntityManager entityManager;

    @Test
    void registraRotacionaBloqueiaReplayERevogaSemPersistirTokensEmClaro() {
        var user = registrations.register(new RegisterRequest("Pessoa Teste",
                "refresh-" + UUID.randomUUID() + "@example.test", "SenhaTeste123!", Role.USER));
        String original = refresh.issue(user);
        entityManager.flush();
        entityManager.clear();

        String storedHash = (String) entityManager.createNativeQuery(
                "SELECT token_hash FROM refresh_sessions WHERE user_id = :id")
                .setParameter("id", user.getId()).getSingleResult();
        assertTrue(storedHash.matches("[a-f0-9]{64}"));
        assertNotEquals(original, storedHash);

        var next = refresh.rotate(original);
        assertEquals(user.getId(), next.user().getId());
        assertEquals(user.getId(), jwt.getUserId(jwt.issue(next.user())));
        assertNotEquals(original, next.refreshToken());
        assertThrows(ApiException.class, () -> refresh.rotate(original));

        refresh.revoke(next.refreshToken());
        assertThrows(ApiException.class, () -> refresh.rotate(next.refreshToken()));
    }
}
