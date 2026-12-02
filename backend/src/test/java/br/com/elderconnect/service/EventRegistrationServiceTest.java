package br.com.elderconnect.service;

import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import br.com.elderconnect.repository.EventRegistrationRepository;
import br.com.elderconnect.repository.EventRepository;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EventRegistrationServiceTest {
    EventRepository events = mock(EventRepository.class);
    EventRegistrationRepository registrations = mock(EventRegistrationRepository.class);
    EventRegistrationService service = new EventRegistrationService(events, registrations);

    User actor(Role role) {
        User u = new User("Pessoa Teste", "pessoa@example.test", "hash", role);
        ReflectionTestUtils.setField(u, "id", UUID.randomUUID());
        return u;
    }

    @Test void participanteNaoConsegueConsultarListaDeNomes() {
        var exception = assertThrows(ApiException.class,
                () -> service.attendees(actor(Role.USER), UUID.randomUUID()));
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verifyNoInteractions(events, registrations);
    }

    @Test void organizadorNaoConsegueSeInscrever() {
        var exception = assertThrows(ApiException.class,
                () -> service.join(actor(Role.ORGANIZER), UUID.randomUUID()));
        assertEquals(HttpStatus.FORBIDDEN, exception.getStatus());
        verifyNoInteractions(events, registrations);
    }

    @Test void semAutenticacaoNaoConsegueConsultarInscricoes() {
        var exception = assertThrows(ApiException.class, () -> service.mine(null));
        assertEquals(HttpStatus.UNAUTHORIZED, exception.getStatus());
    }
}
