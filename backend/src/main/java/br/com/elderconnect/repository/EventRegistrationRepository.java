package br.com.elderconnect.repository;

import br.com.elderconnect.model.EventRegistration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EventRegistrationRepository extends JpaRepository<EventRegistration, UUID> {
    long countByEvent_IdAndStatus(UUID eventId, String status);
    Optional<EventRegistration> findByUser_IdAndEvent_Id(UUID userId, UUID eventId);

    @EntityGraph(attributePaths = "event")
    List<EventRegistration> findByUser_IdAndStatus(UUID userId, String status);

    @EntityGraph(attributePaths = "user")
    List<EventRegistration> findByEvent_IdAndStatusOrderByCreatedAtAsc(UUID eventId, String status);
}
