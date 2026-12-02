package br.com.elderconnect.service;

import br.com.elderconnect.dto.CreateEventRequest;
import br.com.elderconnect.dto.EventResponse;
import br.com.elderconnect.exception.ApiException;
import br.com.elderconnect.model.Event;
import br.com.elderconnect.model.Role;
import br.com.elderconnect.model.User;
import br.com.elderconnect.repository.CategoryRepository;
import br.com.elderconnect.repository.EventRepository;
import br.com.elderconnect.repository.EventRegistrationRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventService {
    private static final String PUBLISHED = "PUBLISHED";
    private static final BigDecimal MAX_PRICE = new BigDecimal("99999999.99");
    private final EventRepository events;
    private final CategoryRepository categories;
    private final EventRegistrationRepository registrations;

    public EventService(EventRepository events, CategoryRepository categories,
            EventRegistrationRepository registrations) {
        this.events = events;
        this.categories = categories;
        this.registrations = registrations;
    }

    @Transactional
    public EventResponse publish(User user, CreateEventRequest input) {
        if (user == null) throw new ApiException(HttpStatus.UNAUTHORIZED,
                "UNAUTHORIZED", "Entre na sua conta para publicar um evento.");
        if (user.getRole() != Role.ORGANIZER) throw new ApiException(HttpStatus.FORBIDDEN,
                "ORGANIZER_REQUIRED", "Somente organizadores podem publicar eventos.");
        if (input == null) throw invalid("Preencha os dados do evento.");

        String title = required(input.title(), "nome do evento", 4, 200);
        String description = required(input.description(), "descricao", 10, 5000);
        String categoryId = required(input.categoryId(), "categoria", 2, 64).toLowerCase(Locale.ROOT);
        if (!categories.existsById(categoryId)) throw invalid("Selecione uma categoria valida.");
        if (input.startsAt() == null || !input.startsAt().isAfter(Instant.now()))
            throw invalid("Escolha uma data e horario no futuro.");

        String city = required(input.city(), "cidade", 2, 100);
        String neighborhood = optional(input.neighborhood(), "bairro", 100);
        String address = required(input.address(), "endereco", 5, 255);
        if (input.state() != null && !"SE".equals(input.state().trim().toUpperCase(Locale.ROOT)))
            throw invalid("Nesta etapa, os eventos devem acontecer em Sergipe (SE).");
        if (input.capacity() == null || input.capacity() < 1 || input.capacity() > 10000)
            throw invalid("Informe entre 1 e 10.000 vagas.");
        if (input.price() == null || input.price().signum() < 0 ||
                input.price().compareTo(MAX_PRICE) > 0 || input.price().scale() > 2)
            throw invalid("Informe um valor valido, com ate duas casas decimais (0 para gratuito).");
        String image = optional(input.image(), "imagem", 2048);
        if (!image.isEmpty()) validateImageUrl(image);

        var event = new Event(user, categoryId, title, description, input.startsAt(),
                city, neighborhood, address, input.capacity(),
                input.price().setScale(2, RoundingMode.UNNECESSARY), image);
        return response(events.saveAndFlush(event));
    }

    @Transactional(readOnly = true)
    public List<EventResponse> listPublished() {
        return events.findByStatusAndStartsAtAfterOrderByStartsAtAsc(PUBLISHED, Instant.now())
                .stream().map(this::response).toList();
    }

    @Transactional(readOnly = true)
    public EventResponse findPublished(UUID eventId) {
        return events.findByIdAndStatus(eventId, PUBLISHED)
                .map(this::response)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND,
                        "EVENT_NOT_FOUND", "Evento nao encontrado."));
    }

    private EventResponse response(Event event) {
        return EventResponse.from(event, registrations.countByEvent_IdAndStatus(event.getId(), "ACTIVE"));
    }

    private static String required(String text, String label, int min, int max) {
        String value = text == null ? "" : text.trim();
        if (value.length() < min || value.length() > max)
            throw invalid("Informe " + label + " com " + min + " a " + max + " caracteres.");
        return value;
    }

    private static String optional(String text, String label, int max) {
        String value = text == null ? "" : text.trim();
        if (value.length() > max) throw invalid("O campo " + label + " e muito longo.");
        return value;
    }

    private static void validateImageUrl(String image) {
        URI uri;
        try { uri = URI.create(image); }
        catch (IllegalArgumentException exception) {
            throw invalid("Informe um link HTTP ou HTTPS valido para a imagem.");
        }
        String scheme = uri.getScheme();
        if (uri.getHost() == null || scheme == null ||
                !(scheme.equalsIgnoreCase("https") || scheme.equalsIgnoreCase("http")) ||
                uri.getUserInfo() != null)
            throw invalid("Informe um link HTTP ou HTTPS valido para a imagem.");
    }

    private static ApiException invalid(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, "INVALID_EVENT", message);
    }
}
