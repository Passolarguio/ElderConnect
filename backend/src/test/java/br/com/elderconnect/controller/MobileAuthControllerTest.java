package br.com.elderconnect.controller;

import br.com.elderconnect.dto.LoginRequest;
import br.com.elderconnect.dto.MobileRefreshRequest;
import br.com.elderconnect.dto.RegisterRequest;
import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import br.com.elderconnect.security.AuthOriginGuard;
import br.com.elderconnect.security.JwtService;
import br.com.elderconnect.service.LoginService;
import br.com.elderconnect.service.RefreshSessionService;
import br.com.elderconnect.service.RegistrationService;
import jakarta.servlet.http.HttpServletRequest;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class MobileAuthControllerTest {
    private final RegistrationService registration = mock(RegistrationService.class);
    private final LoginService login = mock(LoginService.class);
    private final JwtService jwt = mock(JwtService.class);
    private final RefreshSessionService sessions = mock(RefreshSessionService.class);
    private final AuthOriginGuard origins = mock(AuthOriginGuard.class);
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final MobileAuthController controller =
            new MobileAuthController(registration, login, jwt, sessions, origins);

    private User saved() {
        User user = new User("Pessoa Teste", "pessoa@example.test", "hash", Role.USER);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    @Test void loginMobileNaoDependeDeCookie() {
        User user = saved();
        when(login.authenticate(any())).thenReturn(user);
        when(sessions.issue(user)).thenReturn("refresh-opaco");
        when(jwt.issue(user)).thenReturn("jwt-curto");

        var result = controller.login(new LoginRequest("pessoa@example.test", "senha"), request);
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals("jwt-curto", result.getBody().token());
        assertEquals("refresh-opaco", result.getBody().refreshToken());
        assertEquals(user.getId(), result.getBody().user().id());
        assertNull(result.getHeaders().getFirst(HttpHeaders.SET_COOKIE));
        assertEquals("no-store", result.getHeaders().getFirst(HttpHeaders.CACHE_CONTROL));
        verify(origins).check(request);
    }

    @Test void cadastroMobileReutilizaRegistroExistente() {
        User user = saved();
        when(registration.register(any())).thenReturn(user);
        when(sessions.issue(user)).thenReturn("refresh");
        when(jwt.issue(user)).thenReturn("access");
        var result = controller.register(new RegisterRequest("Pessoa Teste", "pessoa@example.test", "Senha123!", Role.USER), request);
        assertEquals(HttpStatus.CREATED, result.getStatusCode());
        assertEquals("refresh", result.getBody().refreshToken());
    }

    @Test void refreshRotacionaUsandoServicoCompartilhado() {
        User user = saved();
        when(sessions.rotate("refresh-antigo"))
                .thenReturn(new RefreshSessionService.RotatedSession(user, "refresh-novo"));
        when(jwt.issue(user)).thenReturn("jwt-novo");
        var result = controller.refresh(new MobileRefreshRequest("refresh-antigo"), request);
        assertEquals(HttpStatus.OK, result.getStatusCode());
        assertEquals("refresh-novo", result.getBody().refreshToken());
        assertEquals("jwt-novo", result.getBody().token());
        verify(sessions).rotate("refresh-antigo");
    }

    @Test void logoutRevogaTokenEDevolve204() {
        var result = controller.logout(new MobileRefreshRequest("token"), request);
        assertEquals(HttpStatus.NO_CONTENT, result.getStatusCode());
        verify(sessions).revoke("token");
        verify(origins).check(request);
    }
}
