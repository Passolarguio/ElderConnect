package br.com.elderconnect.model;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "registrations")
public class EventRegistration {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "event_id", nullable = false)
    private Event event;

    @Column(name = "status", nullable = false, length = 20)
    private String status = "ACTIVE";

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected EventRegistration() {}
    public EventRegistration(User user, Event event) {
        this.user = user;
        this.event = event;
    }
    @PrePersist
    void prePersist() {if (createdAt == null) createdAt = Instant.now();}

    public UUID getId() {return id;}
    public User getUser() {return user;}
    public Event getEvent() {return event;}
    public String getStatus() {return status;}
    public Instant getCreatedAt() {return createdAt;}
    public void activate() {status = "ACTIVE";}
    public void cancel() {status = "CANCELLED";}
}
