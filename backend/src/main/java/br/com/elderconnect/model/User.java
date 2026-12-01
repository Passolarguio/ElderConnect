package br.com.elderconnect.model;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;
    @Column(name = "name", nullable = false, length = 120)
    private String name;
    @Column(name = "email", nullable = false, length = 254)
    private String email;
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;
    @Enumerated(EnumType.STRING)
    @Column(name = "role", nullable = false, length = 16)
    private Role role;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "age")
    private Integer age;
    @Column(name = "city", length = 100)
    private String city;
    @Column(name = "state", nullable = false, length = 2)
    private String state = "SE";
    @Column(name = "avatar_url", columnDefinition = "text")
    private String avatarUrl;
    @Column(name = "latitude")
    private Double latitude;
    @Column(name = "longitude")
    private Double longitude;

    // Catalogo validado pelo InterestRepository; tabela associativa do Lucas.
    // EAGER: a resposta de login e o filtro JWT constroem UserResponse fora de transacoes.
    @ElementCollection(fetch = FetchType.EAGER)
    @CollectionTable(name = "user_interests", joinColumns = @JoinColumn(name = "user_id"))
    @Column(name = "interest_id", nullable = false, length = 64)
    private Set<String> interests = new LinkedHashSet<>();

    protected User() {}
    public User(String name, String email, String passwordHash, Role role) {
        this.name = Objects.requireNonNull(name).trim();
        this.email = Objects.requireNonNull(email).trim().toLowerCase(Locale.ROOT);
        this.passwordHash = Objects.requireNonNull(passwordHash);
        this.role = Objects.requireNonNull(role);
    }
    @PrePersist void beforeInsert() { if(createdAt == null) createdAt = Instant.now(); }
    public UUID getId() { return id; }
    public String getName() { return name; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public Role getRole() { return role; }
    public Instant getCreatedAt() { return createdAt; }
    public Integer getAge() { return age; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getAvatarUrl() { return avatarUrl; }
    public Double getLatitude() { return latitude; }
    public Double getLongitude() { return longitude; }
    public Set<String> getInterests() { return interests; }
    public void setName(String name) { this.name = Objects.requireNonNull(name).trim(); }
    public void setEmail(String email) { this.email = Objects.requireNonNull(email).trim().toLowerCase(Locale.ROOT); }
    public void setPasswordHash(String hash) { this.passwordHash = Objects.requireNonNull(hash); }
    public void setRole(Role role) { this.role = Objects.requireNonNull(role); }
    public void setAge(Integer age) { this.age = age; }
    public void setCity(String city) { this.city = city; }
    public void setState(String state) { this.state = state; }
    public void setAvatarUrl(String avatarUrl) { this.avatarUrl = avatarUrl; }
    public void setLatitude(Double latitude) { this.latitude = latitude; }
    public void setLongitude(Double longitude) { this.longitude = longitude; }
}
