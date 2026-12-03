package cl.jugandoensantiago.exploration.domain;

import java.time.Instant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Historial de progreso. La clave única hace que cada recompensa sea idempotente. */
@Entity
@Table(name = "game_events",
       uniqueConstraints = @UniqueConstraint(columnNames = {"userId", "locationId", "type"}))
public class GameEvent {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long userId;
    @Column(nullable = false, length = 80)
    private String locationId;
    @Column(nullable = false, length = 20)
    private String type;
    @Column(nullable = false, length = 160)
    private String title;
    @Column(nullable = false, length = 500)
    private String detail;
    @Column(nullable = false)
    private int points;
    @Column(nullable = false)
    private Instant occurredAt;

    protected GameEvent() {}

    public GameEvent(Long userId, String locationId, String type, String title,
                     String detail, int points, Instant occurredAt) {
        this.userId = userId;
        this.locationId = locationId;
        this.type = type;
        this.title = title;
        this.detail = detail;
        this.points = points;
        this.occurredAt = occurredAt;
    }

    public Long getId() { return id; }
    public Long getUserId() { return userId; }
    public String getLocationId() { return locationId; }
    public String getType() { return type; }
    public String getTitle() { return title; }
    public String getDetail() { return detail; }
    public int getPoints() { return points; }
    public Instant getOccurredAt() { return occurredAt; }
}