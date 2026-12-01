package br.com.elderconnect.controller;

import br.com.elderconnect.dto.LoginRequest;
import br.com.elderconnect.dto.RegisterRequest;
import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import br.com.elderconnect.security.AuthOriginGuard;
import br.com.elderconnect.security.JwtService;
import br.com.elderconnect.security.RefreshCookieManager;
import br.com.elderconnect.service.LoginService;
import br.com.elderconnect.service.RefreshSessionService;
import br.com.elderconnect.service.RegistrationService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthControllerTest {
    private final RegistrationService registration = mock(RegistrationService.class);
    private final LoginService login = mock(LoginService.class);
    private final JwtService jwt = mock(JwtService.class);
    private final RefreshSessionService sessions = mock(RefreshSessionService.class);
    private final RefreshCookieManager cookies = new RefreshCookieManager(false, "Lax", 7);
    private final AuthOriginGuard origins = mock(AuthOriginGuard.class);
    private final HttpServletRequest request = mock(HttpServletRequest.class);
    private final AuthController controller = new AuthController(registration, login, jwt, sessions, cookies, origins);

    private static User storedUser(Role role) {
        User user = new User("Pessoa Teste", "ana@example.test", "$2a$hash-interno", role);
        org.springframework.test.util.ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }

    @Test
    void cadastroRetornaTokenESetaCookieHttpOnlySemExporSenha() {
        var input = new RegisterRequest("Ana Silva", "ana@example.test", "SenhaSegura123!", Role.USER);
        var user = storedUser(Role.USER);
        when(registration.register(input)).thenReturn(user);
        when(sessions.issue(user)).thenReturn("token-refresh-de-exemplo");
        when(jwt.issue(user)).thenReturn("token-assinado");

        var result = controller.register(input, request);

        assertEquals(HttpStatus.CREATED, result.getStatusCode());
        assertNotNull(result.getBody());
        assertEquals("token-assinado", result.getBody().token());
        assertEquals(Role.USER, result.getBody().user().role());
        assertTrue(result.getHeaders().getFirst(HttpHeaders.SET_COOKIE).contains("HttpOnly"));
        assertFalse(result.getBody().toString().contains("token-refresh-de-exemplo"));
        assertTrue(java.util.Arrays.stream(result.getBody().user().getClass().getRecordComponents())
                .noneMatch(c -> c.getName().toLowerCase().contains("password")));
    }

    @Test
    void loginDeOrganizadorRetornaTokenEPerfilComCookie() {
        var input = new LoginRequest("org@example.test", "Senha123!");
        var user = storedUser(Role.ORGANIZER);
        when(login.authenticate(input)).thenReturn(user);
        when(sessions.issue(user)).thenReturn("refresh-opaco");
        when(jwt.issue(user)).thenReturn("token-organizador");

        var response = controller.login(input, request);

        assertEquals("token-organizador", response.getBody().token());
        assertEquals(Role.ORGANIZER, response.getBody().user().role());
        assertNotNull(response.getHeaders().getFirst(HttpHeaders.SET_COOKIE));
    }

    @Test
    void refreshGeraNovoAccessTokenENovoCookie() {
        var user = storedUser(Role.USER);
        when(sessions.rotate("refresh-antigo"))
                .thenReturn(new RefreshSessionService.RotatedSession(user, "refresh-novo"));
        when(jwt.issue(user)).thenReturn("jwt-novo");

        var response = controller.refresh("refresh-antigo", request);

        assertEquals("jwt-novo", response.getBody().token());
        assertTrue(response.getHeaders().getFirst(HttpHeaders.SET_COOKIE).contains("refresh-novo"));
    }

    @Test
    void logoutRevogaTokenERemoveCookie() {
        var response = controller.logout("refresh-a-revogar", request);
        verify(sessions).revoke("refresh-a-revogar");
        assertEquals(HttpStatus.NO_CONTENT, response.getStatusCode());
        assertTrue(response.getHeaders().getFirst(HttpHeaders.SET_COOKIE).contains("Max-Age=0"));
    }
}
