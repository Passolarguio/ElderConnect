package br.com.elderconnect.security;

import br.com.elderconnect.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AuthOriginGuardTest {
    private final AuthOriginGuard guard = new AuthOriginGuard("http://localhost:5173");

    @Test
    void aceitaOrigemFrontendPermitida() {
        var req = mock(HttpServletRequest.class);
        when(req.getHeader("Origin")).thenReturn("http://localhost:5173");
        assertDoesNotThrow(() -> guard.check(req));
    }

    @Test
    void rejeitaSiteEstranho() {
        var req = mock(HttpServletRequest.class);
        when(req.getHeader("Origin")).thenReturn("https://site-malicioso.test");
        assertThrows(ApiException.class, () -> guard.check(req));
    }

    @Test
    void rejeitaCrossSiteSemHeaderOrigin() {
        var req = mock(HttpServletRequest.class);
        when(req.getHeader("Sec-Fetch-Site")).thenReturn("cross-site");
        assertThrows(ApiException.class, () -> guard.check(req));
    }
}
