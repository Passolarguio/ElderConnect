package br.com.elderconnect.repository;

import br.com.elderconnect.model.EventFavorite;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface EventFavoriteRepository extends JpaRepository<EventFavorite, UUID> {
    @Query("select f.event.id from EventFavorite f where f.user.id = :userId order by f.createdAt desc")
    List<UUID> findEventIdsByUser(@Param("userId") UUID userId);

    /** ON CONFLICT torna o segundo clique seguro inclusive em abas simultaneas. */
    @Modifying(flushAutomatically = true)
    @Query(value = "INSERT INTO favorites (id, user_id, event_id) VALUES (:id, :userId, :eventId) "
            + "ON CONFLICT (user_id, event_id) DO NOTHING", nativeQuery = true)
    int insertIfAbsent(@Param("id") UUID id, @Param("userId") UUID userId,
            @Param("eventId") UUID eventId);

    @Modifying(flushAutomatically = true)
    @Query(value = "DELETE FROM favorites WHERE user_id = :userId AND event_id = :eventId", nativeQuery = true)
    int removeByUserAndEvent(@Param("userId") UUID userId, @Param("eventId") UUID eventId);
}
