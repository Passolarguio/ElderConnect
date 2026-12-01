package br.com.elderconnect.security;

import java.time.Duration;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/** Cookie host-only; refresh token nunca faz parte do JSON nem de localStorage. */
@Component
public class RefreshCookieManager {
    public static final String NAME = "elderconnect_refresh";
    private static final String PATH = "/api/auth";
    private final boolean secure;
    private final String sameSite;
    private final Duration lifetime;

    public RefreshCookieManager(@Value("${AUTH_COOKIE_SECURE:false}") boolean secure,
            @Value("${AUTH_COOKIE_SAMESITE:Lax}") String sameSite,
            @Value("${AUTH_REFRESH_DAYS:7}") long ttlDays) {
        if (ttlDays < 1 || ttlDays > 30) {
            throw new IllegalArgumentException("AUTH_REFRESH_DAYS deve ficar entre 1 e 30.");
        }
        String normalized = sameSite == null ? "" : sameSite.trim().toLowerCase(Locale.ROOT);
        this.sameSite = switch (normalized) {
            case "lax" -> "Lax";
            case "strict" -> "Strict";
            case "none" -> "None";
            default -> throw new IllegalArgumentException("AUTH_COOKIE_SAMESITE deve ser Lax, Strict ou None.");
        };
        if (this.sameSite.equals("None") && !secure) {
            throw new IllegalArgumentException("SameSite=None exige AUTH_COOKIE_SECURE=true.");
        }
        this.secure = secure;
        this.lifetime = Duration.ofDays(ttlDays);
    }

    public String issue(String refreshToken) {
        return ResponseCookie.from(NAME, refreshToken)
                .httpOnly(true).secure(secure).sameSite(sameSite).path(PATH)
                .maxAge(lifetime).build().toString();
    }

    public String clear() {
        return ResponseCookie.from(NAME, "")
                .httpOnly(true).secure(secure).sameSite(sameSite).path(PATH)
                .maxAge(Duration.ZERO).build().toString();
    }
}
