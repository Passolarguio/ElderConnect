package br.com.elderconnect.service;

import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.RefreshSession;
import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import br.com.elderconnect.repository.RefreshSessionRepository;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class RefreshSessionServiceTest {
    private final RefreshSessionRepository repository = mock(RefreshSessionRepository.class);
    private final RefreshSessionService service = new RefreshSessionService(repository, 7);

    private static User user() {
        var user = new User("Ana", "ana@example.test", "hash", Role.USER);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    @Test
    void criaTokenForteESalvaSomenteHash() {
        var user = user();
        String raw = service.issue(user);
        assertTrue(raw.matches("[A-Za-z0-9_-]{43}"));
        var captor = org.mockito.ArgumentCaptor.forClass(RefreshSession.class);
        verify(repository).save(captor.capture());
        RefreshSession stored = captor.getValue();
        assertEquals(user, stored.getUser());
        assertTrue(stored.getTokenHash().matches("[a-f0-9]{64}"));
        assertFalse(stored.getTokenHash().equals(raw));
        assertTrue(stored.getExpiresAt().isAfter(Instant.now().plusSeconds(6 * 86400)));
    }

    @Test
    void rotacionaUmaVezERejeitaReutilizacao() {
        var user = user();
        String old = service.issue(user);
        var captor = org.mockito.ArgumentCaptor.forClass(RefreshSession.class);
        verify(repository).save(captor.capture());
        var original = captor.getValue();
        when(repository.findByTokenHashForUpdate(original.getTokenHash())).thenReturn(Optional.of(original));

        var result = service.rotate(old);
        assertEquals(user, result.user());
        assertNotEquals(old, result.refreshToken());
        assertNotNull(original.getRevokedAt());
        assertThrows(ApiException.class, () -> service.rotate(old));
    }

    @Test
    void expiradoNaoRenova() {
        var expired = new RefreshSession(user(), "a".repeat(64), Instant.now().minusSeconds(1));
        String raw = service.issue(user());
        var captor = org.mockito.ArgumentCaptor.forClass(RefreshSession.class);
        verify(repository, atLeastOnce()).save(captor.capture());
        String hash = captor.getAllValues().get(0).getTokenHash();
        when(repository.findByTokenHashForUpdate(hash)).thenReturn(Optional.of(expired));
        assertThrows(ApiException.class, () -> service.rotate(raw));
    }

    @Test
    void tokenMalformadoNaoChegaAoRepositorio() {
        assertThrows(ApiException.class, () -> service.rotate("token-curto"));
        verifyNoInteractions(repository);
    }

    @Test
    void logoutRevogaSessaoSemQuebrarSeRepetido() {
        String raw = service.issue(user());
        var captor = org.mockito.ArgumentCaptor.forClass(RefreshSession.class);
        verify(repository).save(captor.capture());
        var saved = captor.getValue();
        when(repository.findByTokenHashForUpdate(saved.getTokenHash())).thenReturn(Optional.of(saved));
        service.revoke(raw);
        Instant firstRevocation = saved.getRevokedAt();
        assertNotNull(firstRevocation);
        service.revoke(raw);
        assertEquals(firstRevocation, saved.getRevokedAt());
    }
}
