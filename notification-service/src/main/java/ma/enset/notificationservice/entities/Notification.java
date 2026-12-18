package ma.enset.notificationservice.entities;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Notification envoyee au client apres la decision du conseiller
@Entity
@Table(name = "notifications")
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Identifiant de l'evenement Kafka : unique pour eviter les doublons
    @Column(unique = true, nullable = false)
    private String eventId;

    private String reference;
    private String clientId;
    private String status;

    @Column(length = 1000)
    private String message;

    private LocalDateTime createdAt;

    @Column(name = "read_flag")
    private boolean read;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getEventId() { return eventId; }
    public void setEventId(String eventId) { this.eventId = eventId; }

    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }

    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public boolean isRead() { return read; }
    public void setRead(boolean read) { this.read = read; }
}