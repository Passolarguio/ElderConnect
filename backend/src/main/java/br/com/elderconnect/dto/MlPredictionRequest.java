package br.com.elderconnect.dto;

import java.math.BigDecimal;
import java.util.List;

/** Informacoes minimizadas: nunca transmite email, senha, JWT, nome ou coordenadas ao ML. */
public record MlPredictionRequest(
        List<String> userInterests,
        String city,
        List<CandidateEvent> candidateEvents) {
    public record CandidateEvent(
            String id, String categoryId, String city,
            BigDecimal price, Double distanceKm) {}
}
