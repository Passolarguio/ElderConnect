package br.com.elderconnect.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

/** Favorito persistente: nunca armazena lista de IDs no navegador. */
@Entity
@Table(name = "favorites", uniqueConstraints =
        @UniqueConstraint(name = "uq_favorites_user_event", columnNames = {"user_id", "event_id"}))
public class EventFavorite {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected EventFavorite() {}
    public UUID getId() {return id;}
    public User getUser() {return user;}
    public Event getEvent() {return event;}
    public Instant getCreatedAt() {return createdAt;}
}
