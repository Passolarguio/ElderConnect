package br.com.elderconnect.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "events")
public class Event {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizer_id", nullable = false)
    private User organizer;

    @Column(name = "category_id", length = 64, nullable = false)
    private String categoryId;
    @Column(name = "title", length = 200, nullable = false)
    private String title;
    @Column(name = "description", nullable = false, columnDefinition = "text")
    private String description;
    @Column(name = "starts_at", nullable = false)
    private Instant startsAt;
    @Column(name = "city", length = 100, nullable = false)
    private String city;
    @Column(name = "neighborhood", length = 100)
    private String neighborhood;
    @Column(name = "state", length = 2, nullable = false)
    private String state;
    @Column(name = "address", length = 255, nullable = false)
    private String address;
    @Column(name = "latitude")
    private Double latitude;
    @Column(name = "longitude")
    private Double longitude;
    @Column(name = "capacity", nullable = false)
    private Integer capacity;
    @Column(name = "price", precision = 10, scale = 2, nullable = false)
    private BigDecimal price;
    @Column(name = "image", columnDefinition = "text")
    private String image;
    @Column(name = "status", length = 20, nullable = false)
    private String status = "PUBLISHED";
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Event() {}

    public Event(User organizer, String categoryId, String title, String description,
            Instant startsAt, String city, String neighborhood, String address,
            int capacity, BigDecimal price, String image) {
        this.organizer = organizer;
        this.categoryId = categoryId;
        this.title = title;
        this.description = description;
        this.startsAt = startsAt;
        this.city = city;
        this.neighborhood = neighborhood;
        this.state = "SE";
        this.address = address;
        this.capacity = capacity;
        this.price = price;
        this.image = image;
    }

    @PrePersist
    void prePersist() { if (createdAt == null) createdAt = Instant.now(); }

    public UUID getId() { return id; }
    public User getOrganizer() { return organizer; }
    public String getCategoryId() { return categoryId; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public Instant getStartsAt() { return startsAt; }
    public String getCity() { return city; }
    public String getNeighborhood() { return neighborhood; }
    public String getState() { return state; }
    public String getAddress() { return address; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public Integer getCapacity() { return capacity; }
    public BigDecimal getPrice() { return price; }
    public String getImage() { return image; }
    public String getStatus() { return status; }
    public Instant getCreatedAt() { return createdAt; }
}
