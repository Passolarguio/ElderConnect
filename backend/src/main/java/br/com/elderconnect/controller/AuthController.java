package br.com.elderconnect.controller;

import br.com.elderconnect.dto.AuthResponse;
import br.com.elderconnect.dto.LoginRequest;
import br.com.elderconnect.dto.RegisterRequest;
import br.com.elderconnect.dto.UserResponse;
import br.com.elderconnect.security.AuthOriginGuard;
import br.com.elderconnect.security.JwtService;
import br.com.elderconnect.security.RefreshCookieManager;
import br.com.elderconnect.service.LoginService;
import br.com.elderconnect.service.RefreshSessionService;
import br.com.elderconnect.service.RegistrationService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {
    private final RegistrationService registration;
    private final LoginService login;
    private final JwtService jwt;
    private final RefreshSessionService refreshSessions;
    private final RefreshCookieManager cookies;
    private final AuthOriginGuard origins;

    public AuthController(RegistrationService registration, LoginService login, JwtService jwt,
            RefreshSessionService refreshSessions, RefreshCookieManager cookies, AuthOriginGuard origins) {
        this.registration = registration;
        this.login = login;
        this.jwt = jwt;
        this.refreshSessions = refreshSessions;
        this.cookies = cookies;
        this.origins = origins;
    }

    @PostMapping("/register")
    public ResponseEntity<AuthResponse> register(@RequestBody RegisterRequest input, HttpServletRequest request) {
        origins.check(request);
        var user = registration.register(input);
        String refresh = refreshSessions.issue(user);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(HttpHeaders.SET_COOKIE, cookies.issue(refresh))
                .body(new AuthResponse(jwt.issue(user), UserResponse.from(user)));
    }

    @PostMapping("/login")
    public ResponseEntity<AuthResponse> login(@RequestBody LoginRequest input, HttpServletRequest request) {
        origins.check(request);
        var user = login.authenticate(input);
        String refresh = refreshSessions.issue(user);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.issue(refresh))
                .body(new AuthResponse(jwt.issue(user), UserResponse.from(user)));
    }

    @PostMapping("/refresh")
    public ResponseEntity<AuthResponse> refresh(
            @CookieValue(name = RefreshCookieManager.NAME, required = false) String refreshToken,
            HttpServletRequest request) {
        origins.check(request);
        var rotated = refreshSessions.rotate(refreshToken);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, cookies.issue(rotated.refreshToken()))
                .body(new AuthResponse(jwt.issue(rotated.user()), UserResponse.from(rotated.user())));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = RefreshCookieManager.NAME, required = false) String refreshToken,
            HttpServletRequest request) {
        origins.check(request);
        refreshSessions.revoke(refreshToken);
        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, cookies.clear())
                .build();
    }
}
