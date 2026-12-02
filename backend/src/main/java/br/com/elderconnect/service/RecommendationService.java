package br.com.elderconnect.service;

import br.com.elderconnect.dto.EventResponse;
import br.com.elderconnect.dto.MlPredictionRequest;
import br.com.elderconnect.dto.MlPredictionResponse;
import br.com.elderconnect.dto.RecommendationResponse;
import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import br.com.elderconnect.service.ml.MlGateway;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

/** Sem ML, devolve vazio: nao inventa scores nem impede o usuario de explorar eventos. */
@Service
public class RecommendationService {
    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);
    private static final int MAX_CANDIDATES = 100;
    private static final int MAX_RESULTS = 12;
    private final EventService eventService;
    private final MlGateway ml;

    public RecommendationService(EventService eventService, MlGateway ml) {
        this.eventService = eventService;
        this.ml = ml;
    }

    public RecommendationResponse recommend(User user) {
        if (user == null) throw new ApiException(HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED", "Entre na sua conta para ver sugestoes.");
        if (user.getRole() != Role.USER) throw new ApiException(HttpStatus.FORBIDDEN,
                "USER_REQUIRED", "As sugestoes sao destinadas aos participantes.");

        List<EventResponse> candidates = eventService.listPublished().stream()
                .filter(e -> e.capacity() != null && e.registeredCount() < e.capacity())
                .limit(MAX_CANDIDATES).toList();
        if (candidates.isEmpty()) return new RecommendationResponse(List.of(), "no-candidates");

        MlPredictionRequest request = new MlPredictionRequest(
                List.copyOf(user.getInterests()), user.getCity() == null ? "" : user.getCity(),
                candidates.stream().map(e -> new MlPredictionRequest.CandidateEvent(
                        e.id().toString(), e.categoryId(), e.city(), e.price(), null)).toList());
        // Sem distancias fabricadas: ainda nao ha coordenadas validas dos eventos cadastrados.
        MlPredictionResponse predicted;
        try {
            predicted = ml.predict(request);
        } catch (Exception ex) {
            log.warn("Servico de recomendacoes indisponivel ({}).", ex.getClass().getSimpleName());
            return RecommendationResponse.unavailable();
        }
        if (predicted == null || predicted.modelVersion() == null
                || !predicted.modelVersion().matches("[A-Za-z0-9_.-]{1,64}")
                || predicted.scores() == null || predicted.scores().size() > MAX_CANDIDATES) {
            return RecommendationResponse.unavailable();
        }
        Map<UUID, EventResponse> eligible = new HashMap<>();
        for (var e : candidates) eligible.put(e.id(), e);
        Map<UUID, Double> scores = new HashMap<>();
        for (var p : predicted.scores()) {
            if (p == null || p.eventId() == null || p.probability() == null
                    || !Double.isFinite(p.probability()) || p.probability() < 0 || p.probability() > 1)
                return RecommendationResponse.unavailable();
            UUID id;
            try {id = UUID.fromString(p.eventId());}
            catch (IllegalArgumentException ex) {return RecommendationResponse.unavailable();}
            if (!eligible.containsKey(id) || scores.putIfAbsent(id, p.probability()) != null)
                return RecommendationResponse.unavailable();
        }
        List<RecommendationResponse.Item> items = new ArrayList<>();
        for (var entry : scores.entrySet()) {
            EventResponse e = eligible.get(entry.getKey());
            items.add(new RecommendationResponse.Item(e, entry.getValue(), reason(user, e)));
        }
        items.sort(Comparator.comparingDouble(RecommendationResponse.Item::score).reversed()
                .thenComparing(x -> x.event().startsAt()));
        return new RecommendationResponse(items.stream().limit(MAX_RESULTS).toList(), predicted.modelVersion());
    }

    // Explicacao baseada SOMENTE em fatos observaveis; nao afirma causalidade do modelo.
    private static String reason(User user, EventResponse event) {
        boolean interest = user.getInterests().contains(event.categoryId());
        boolean nearby = user.getCity() != null && event.city() != null
                && user.getCity().trim().toLowerCase(Locale.ROOT)
                    .equals(event.city().trim().toLowerCase(Locale.ROOT));
        if (interest && nearby) return "Combina com seus interesses e acontece na sua cidade";
        if (interest) return "Combina com um dos interesses que voce escolheu";
        if (nearby) return "Acontece na sua cidade";
        return "Sugestao experimental baseada nas atividades disponiveis";
    }
}
