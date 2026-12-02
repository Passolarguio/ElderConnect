package br.com.elderconnect.repository;

import br.com.elderconnect.model.Event;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

public interface EventRepository extends JpaRepository<Event, UUID> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select e from Event e where e.id = :id")
    Optional<Event> lockById(@Param("id") UUID id);

    // Carrega o organizador em conjunto para evitar consultas extras por evento.
    @EntityGraph(attributePaths = "organizer")
    List<Event> findByStatusAndStartsAtAfterOrderByStartsAtAsc(String status, Instant startsAt);

    @EntityGraph(attributePaths = "organizer")
    Optional<Event> findByIdAndStatus(UUID id, String status);
}
