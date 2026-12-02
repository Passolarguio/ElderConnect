package br.com.elderconnect.dto;

import java.util.List;

/** Contrato publico compartilhado pela Web e pelo React Native. */
public record RecommendationResponse(List<Item> items, String modelVersion) {
    public record Item(EventResponse event, double score, String reason) {}
    public static RecommendationResponse unavailable() {
        return new RecommendationResponse(List.of(), "unavailable");
    }
}
