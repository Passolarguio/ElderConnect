package br.com.elderconnect.controller;

import br.com.elderconnect.dto.UserResponse;
import br.com.elderconnect.model.User;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Dados da conta associada ao JWT validado pelo JwtAuthenticationFilter. */
@RestController
@RequestMapping("/api/users")
public class MeController {
    @GetMapping("/me")
    public UserResponse me(@AuthenticationPrincipal User user) {
        return UserResponse.from(user);
    }
}
