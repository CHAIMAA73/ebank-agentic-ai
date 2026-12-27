package ma.enset.creditservice.entities;

import jakarta.persistence.*;

import java.time.LocalDateTime;

// Liaison entre un compte E-Bank (client Keycloak) et un compte Telegram (chatId)
@Entity
@Table(name = "telegram_links")
public class TelegramLink {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // Identifiant du client E-Bank (preferred_username Keycloak)
    @Column(unique = true, nullable = false)
    private String clientId;

    // Identifiant du chat Telegram, rempli quand la liaison est terminee
    @Column(unique = true)
    private String chatId;

    // Code a usage unique genere depuis Angular, valable 10 minutes
    @Column(unique = true)
    private String linkCode;
    private LocalDateTime codeExpiresAt;

    private LocalDateTime linkedAt;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getClientId() { return clientId; }
    public void setClientId(String clientId) { this.clientId = clientId; }

    public String getChatId() { return chatId; }
    public void setChatId(String chatId) { this.chatId = chatId; }

    public String getLinkCode() { return linkCode; }
    public void setLinkCode(String linkCode) { this.linkCode = linkCode; }

    public LocalDateTime getCodeExpiresAt() { return codeExpiresAt; }
    public void setCodeExpiresAt(LocalDateTime codeExpiresAt) { this.codeExpiresAt = codeExpiresAt; }

    public LocalDateTime getLinkedAt() { return linkedAt; }
    public void setLinkedAt(LocalDateTime linkedAt) { this.linkedAt = linkedAt; }
}