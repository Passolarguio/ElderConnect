package br.com.elderconnect.dto;

import java.util.List;

/** Resposta da API Python /predict. Os IDs serao checados contra eventos do banco. */
public record MlPredictionResponse(String modelVersion, List<Score> scores) {
    public record Score(String eventId, Double probability) {}
}
