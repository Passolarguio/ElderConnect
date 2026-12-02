package br.com.elderconnect.service;

import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.Event;
import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import br.com.elderconnect.repository.EventFavoriteRepository;
import br.com.elderconnect.repository.EventRepository;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class EventFavoriteServiceTest {
    final EventFavoriteRepository favorites = mock(EventFavoriteRepository.class);
    final EventRepository events = mock(EventRepository.class);
    final EventFavoriteService service = new EventFavoriteService(favorites, events);

    private static User person(Role role) {
        User user = new User("Pessoa Teste", "pessoa@example.test", "hash", role);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    @Test void naoPermiteOrganizadorFavoritar() {
        var exception = assertThrows(ApiException.class,
                () -> service.add(person(Role.ORGANIZER), UUID.randomUUID()));
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verifyNoInteractions(favorites, events);
    }

    @Test void exigeUsuarioAutenticado() {
        var exception = assertThrows(ApiException.class, () -> service.mine(null));
        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
        verifyNoInteractions(favorites, events);
    }

    @Test void rejeitaEventoInexistente() {
        var user = person(Role.USER);
        var id = UUID.randomUUID();
        when(events.findByIdAndStatus(id, "PUBLISHED")).thenReturn(Optional.empty());
        var exception = assertThrows(ApiException.class, () -> service.add(user, id));
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatus());
        verifyNoInteractions(favorites);
    }

    @Test void cliqueRepetidoNaoDuplicaFavoritos() {
        var user = person(Role.USER);
        var id = UUID.randomUUID();
        when(events.findByIdAndStatus(id, "PUBLISHED")).thenReturn(Optional.of(mock(Event.class)));
        when(favorites.insertIfAbsent(any(UUID.class), eq(user.getId()), eq(id))).thenReturn(1, 0);
        assertTrue(service.add(user, id));
        assertFalse(service.add(user, id));
        verify(favorites, times(2)).insertIfAbsent(any(UUID.class), eq(user.getId()), eq(id));
    }

    @Test void retornaFavoritosSomenteDoUsuario() {
        var user = person(Role.USER);
        var id = UUID.randomUUID();
        when(favorites.findEventIdsByUser(user.getId())).thenReturn(List.of(id));
        assertEquals(List.of(id), service.mine(user).eventIds());
    }
}
