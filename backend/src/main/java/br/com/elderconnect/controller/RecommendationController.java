package br.com.elderconnect.controller;

import br.com.elderconnect.dto.RecommendationResponse;
import br.com.elderconnect.model.User;
import br.com.elderconnect.service.RecommendationService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class RecommendationController {
    private final RecommendationService service;
    public RecommendationController(RecommendationService service) {this.service = service;}

    @GetMapping("/api/recommendations")
    public RecommendationResponse recommendations(@AuthenticationPrincipal User user) {
        return service.recommend(user);
    }
}
