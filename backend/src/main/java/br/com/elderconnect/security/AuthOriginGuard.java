package br.com.elderconnect.security;

import br.com.elderconnect.exception.ApiException;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;

/** Protecao adicional contra requisicoes cross-site indevidas nas rotas com cookie. */
@Component
public class AuthOriginGuard {
    private final Set<String> allowedOrigins;

    public AuthOriginGuard(@Value("${ELDERCONNECT_CORS_ORIGINS:http://localhost:5173,http://127.0.0.1:5173,https://passolarguio.github.io}")
            String origins) {
        allowedOrigins = Arrays.stream(origins.split(","))
                .map(String::trim).filter(s -> !s.isBlank()).collect(Collectors.toUnmodifiableSet());
    }

    public void check(HttpServletRequest request) {
        String origin = request.getHeader("Origin");
        if (origin != null) {
            boolean standardPort = ("http".equalsIgnoreCase(request.getScheme()) && request.getServerPort() == 80)
                    || ("https".equalsIgnoreCase(request.getScheme()) && request.getServerPort() == 443);
            String ownOrigin = request.getScheme() + "://" + request.getServerName()
                    + (standardPort ? "" : ":" + request.getServerPort());
            if (!origin.equals(ownOrigin) && !allowedOrigins.contains(origin)) {
                throw forbidden();
            }
        } else if ("cross-site".equalsIgnoreCase(request.getHeader("Sec-Fetch-Site"))) {
            throw forbidden();
        }
    }

    private static ApiException forbidden() {
        return new ApiException(HttpStatus.FORBIDDEN, "ORIGIN_NOT_ALLOWED",
                "Origem de autenticacao nao autorizada.");
    }
}
