package br.com.elderconnect.controller;

import br.com.elderconnect.dto.LoginRequest;
import br.com.elderconnect.dto.MobileAuthResponse;
import br.com.elderconnect.dto.MobileRefreshRequest;
import br.com.elderconnect.dto.RegisterRequest;
import br.com.elderconnect.dto.UserResponse;
import br.com.elderconnect.model.User;
import br.com.elderconnect.security.AuthOriginGuard;
import br.com.elderconnect.security.JwtService;
import br.com.elderconnect.service.LoginService;
import br.com.elderconnect.service.RefreshSessionService;
import br.com.elderconnect.service.RegistrationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 03J: autenticacao para React Native/Expo. O refresh token so e devolvido no JSON
 * desta API nativa; o site Web continua usando /api/auth/* e cookie HttpOnly.
 * Reutiliza a mesma tabela refresh_sessions com hash SHA-256, rotacao e revogacao.
 */
@RestController
@RequestMapping("/api/auth/mobile")
public class MobileAuthController {
    private final RegistrationService registration;
    private final LoginService login;
    private final JwtService jwt;
    private final RefreshSessionService sessions;
    private final AuthOriginGuard origins;

    public MobileAuthController(RegistrationService registration, LoginService login,
            JwtService jwt, RefreshSessionService sessions, AuthOriginGuard origins) {
        this.registration = registration;
        this.login = login;
        this.jwt = jwt;
        this.sessions = sessions;
        this.origins = origins;
    }

    @PostMapping("/register")
    public ResponseEntity<MobileAuthResponse> register(@RequestBody RegisterRequest input,
            HttpServletRequest request) {
        origins.check(request);
        User user = registration.register(input);
        return response(HttpStatus.CREATED, user, sessions.issue(user));
    }

    @PostMapping("/login")
    public ResponseEntity<MobileAuthResponse> login(@RequestBody LoginRequest input,
            HttpServletRequest request) {
        origins.check(request);
        User user = login.authenticate(input);
        return response(HttpStatus.OK, user, sessions.issue(user));
    }

    @PostMapping("/refresh")
    public ResponseEntity<MobileAuthResponse> refresh(@RequestBody(required = false) MobileRefreshRequest input,
            HttpServletRequest request) {
        origins.check(request);
        var rotated = sessions.rotate(input == null ? null : input.refreshToken());
        return response(HttpStatus.OK, rotated.user(), rotated.refreshToken());
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(@RequestBody(required = false) MobileRefreshRequest input,
            HttpServletRequest request) {
        origins.check(request);
        sessions.revoke(input == null ? null : input.refreshToken());
        return ResponseEntity.noContent()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .build();
    }

    private ResponseEntity<MobileAuthResponse> response(HttpStatus status, User user, String refreshToken) {
        return ResponseEntity.status(status)
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .header(HttpHeaders.PRAGMA, "no-cache")
                .body(new MobileAuthResponse(jwt.issue(user), refreshToken, UserResponse.from(user)));
    }
}
