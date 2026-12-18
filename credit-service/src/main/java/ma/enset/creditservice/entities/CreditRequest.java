package ma.enset.creditservice.entities;

import jakarta.persistence.*;
import ma.enset.creditservice.enums.CreditChannel;
import ma.enset.creditservice.enums.CreditStatus;

import java.time.LocalDateTime;

// Demande de credit deposee par un client (depuis Angular ou Telegram)
@Entity
@Table(name = "credit_requests")
public class CreditRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Reference unique communiquee au client (ex : CR-20261217-4F2A9C)
    @Column(unique = true, nullable = false)
    private String reference;

    // Identite verifiee du client (son identifiant Keycloak)
    @Column(nullable = false)
    private String clientId;

    private Double amount;
    private Integer durationMonths;

    @Enumerated(EnumType.STRING)
    private CreditChannel channel;

    @Enumerated(EnumType.STRING)
    private CreditStatus status;

    private LocalDateTime createdAt;

    // Decision du conseiller
    private LocalDateTime decidedAt;
    private String decisionReason;
    private String decidedBy;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReference() { return reference; }
    public void setReference(String reference) { this.reference = reference; }

    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }

    public Double getAmount() { return amount; }
    public void setAmount(Double amount) { this.amount = amount; }

    public Integer getDurationMonths() { return durationMonths; }
    public void setDurationMonths(Integer durationMonths) { this.durationMonths = durationMonths; }

    public CreditChannel getChannel() { return channel; }
    public void setChannel(CreditChannel channel) { this.channel = channel; }

    public CreditStatus getStatus() { return status; }
    public void setStatus(CreditStatus status) { this.status = status; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getDecidedAt() { return decidedAt; }
    public void setDecidedAt(LocalDateTime decidedAt) { this.decidedAt = decidedAt; }

    public String getDecisionReason() { return decisionReason; }
    public void setDecisionReason(String decisionReason) { this.decisionReason = decisionReason; }

    public String getDecidedBy() { return decidedBy; }
    public void setDecidedBy(String decidedBy) { this.decidedBy = decidedBy; }
}