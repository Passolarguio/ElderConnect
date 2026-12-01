package br.com.elderconnect.security;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class RefreshCookieManagerTest {
    @Test
    void cookieNaoExpostoAoJavaScript() {
        String value = new RefreshCookieManager(true, "Lax", 7).issue("abc123");
        assertTrue(value.contains("HttpOnly"));
        assertTrue(value.contains("Secure"));
        assertTrue(value.contains("SameSite=Lax"));
        assertTrue(value.contains("Path=/api/auth"));
        assertTrue(value.contains("Max-Age=604800"));
    }

    @Test
    void exclusaoDoCookieMantemPath() {
        String value = new RefreshCookieManager(false, "Lax", 7).clear();
        assertTrue(value.contains("Max-Age=0"));
        assertTrue(value.contains("Path=/api/auth"));
    }

    @Test
    void noneExigeHttps() {
        assertThrows(IllegalArgumentException.class, () -> new RefreshCookieManager(false, "None", 7));
    }
}
