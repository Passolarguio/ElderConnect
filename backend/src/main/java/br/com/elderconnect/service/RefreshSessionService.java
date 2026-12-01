package br.com.elderconnect.service;

import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.RefreshSession;
import br.com.elderconnect.model.User;
import br.com.elderconnect.repository.RefreshSessionRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Refresh token opaco, 256 bits, hash no banco, uso unico com rotacao. */
@Service
public class RefreshSessionService {
    private final RefreshSessionRepository sessions;
    private final SecureRandom random = new SecureRandom();
    private final Duration lifetime;

    public RefreshSessionService(RefreshSessionRepository sessions,
            @Value("${AUTH_REFRESH_DAYS:7}") long ttlDays) {
        if (ttlDays < 1 || ttlDays > 30) {
            throw new IllegalArgumentException("AUTH_REFRESH_DAYS deve ficar entre 1 e 30.");
        }
        this.sessions = Objects.requireNonNull(sessions);
        this.lifetime = Duration.ofDays(ttlDays);
    }

    @Transactional
    public String issue(User user) {
        if (user == null || user.getId() == null) {
            throw new IllegalStateException("Salve o usuario antes de emitir refresh token.");
        }
        String raw = newToken();
        sessions.save(new RefreshSession(user, sha256(raw), Instant.now().plus(lifetime)));
        return raw;
    }

    /** Um token valido pode ser usado uma unica vez. O novo assume nova expiracao. */
    @Transactional
    public RotatedSession rotate(String raw) {
        var session = requireActive(raw);
        Instant now = Instant.now();
        session.revoke(now);
        String nextToken = newToken();
        sessions.save(new RefreshSession(session.getUser(), sha256(nextToken), now.plus(lifetime)));
        // A linha antiga esta bloqueada ate o commit; nova transacao nao pode reutiliza-la.
        return new RotatedSession(session.getUser(), nextToken);
    }

    /** Logout idempotente: um token ausente/invalido nao causa alteracoes. */
    @Transactional
    public void revoke(String raw) {
        if (!looksValid(raw)) return;
        sessions.findByTokenHashForUpdate(sha256(raw)).ifPresent(session -> {
            if (session.getRevokedAt() == null) session.revoke(Instant.now());
        });
    }

    private RefreshSession requireActive(String raw) {
        if (!looksValid(raw)) throw invalid();
        var session = sessions.findByTokenHashForUpdate(sha256(raw)).orElseThrow(RefreshSessionService::invalid);
        if (session.getRevokedAt() != null || !session.getExpiresAt().isAfter(Instant.now())) {
            throw invalid();
        }
        return session;
    }

    private static boolean looksValid(String raw) {
        // 32 bytes representados por Base64URL sem padding resultam em 43 caracteres.
        return raw != null && raw.matches("[A-Za-z0-9_-]{43}");
    }

    private String newToken() {
        byte[] secret = new byte[32];
        random.nextBytes(secret);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(secret);
    }

    private static String sha256(String raw) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(raw.getBytes(StandardCharsets.US_ASCII));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 nao disponivel.", e);
        }
    }

    private static ApiException invalid() {
        return new ApiException(HttpStatus.UNAUTHORIZED, "INVALID_REFRESH_TOKEN",
                "Sessao expirada ou invalida. Entre novamente.");
    }

    public record RotatedSession(User user, String refreshToken) { }
}
