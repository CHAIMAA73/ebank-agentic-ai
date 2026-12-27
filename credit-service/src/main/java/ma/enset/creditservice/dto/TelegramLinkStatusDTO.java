package ma.enset.creditservice.dto;

import java.time.LocalDateTime;

// Etat de la liaison Telegram affiche dans Angular
public record TelegramLinkStatusDTO(
        boolean linked,
        LocalDateTime linkedAt,
        String linkCode,
        LocalDateTime codeExpiresAt) {
}