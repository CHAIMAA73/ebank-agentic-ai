package ma.enset.creditservice.services;

import ma.enset.creditservice.dto.TelegramLinkStatusDTO;
import ma.enset.creditservice.entities.TelegramLink;
import ma.enset.creditservice.exceptions.InvalidLinkCodeException;
import ma.enset.creditservice.repositories.TelegramLinkRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
@Transactional
public class TelegramLinkService {

    private static final int CODE_VALIDITY_MINUTES = 10;

    private final TelegramLinkRepository repository;
    private final SecureRandom random = new SecureRandom();

    public TelegramLinkService(TelegramLinkRepository repository) {
        this.repository = repository;
    }

    // Angular : genere un code a 6 chiffres, valable 10 minutes
    public TelegramLinkStatusDTO generateCode(String clientId) {
        TelegramLink link = repository.findByClientId(clientId).orElseGet(() -> {
            TelegramLink newLink = new TelegramLink();
            newLink.setClientId(clientId);
            return newLink;
        });
        String code;
        do {
            code = String.format("%06d", random.nextInt(1_000_000));
        } while (repository.findByLinkCode(code).isPresent());
        link.setLinkCode(code);
        link.setCodeExpiresAt(LocalDateTime.now().plusMinutes(CODE_VALIDITY_MINUTES));
        return toStatus(repository.save(link));
    }

    // Angular : etat de la liaison du client connecte
    @Transactional(readOnly = true)
    public TelegramLinkStatusDTO status(String clientId) {
        return repository.findByClientId(clientId)
                .map(this::toStatus)
                .orElse(new TelegramLinkStatusDTO(false, null, null, null));
    }

    // Telegram : le client envoie son code au bot, on enregistre son chatId
    public String link(String code, String chatId) {
        TelegramLink link = repository.findByLinkCode(code.trim())
                .filter(l -> l.getCodeExpiresAt() != null && l.getCodeExpiresAt().isAfter(LocalDateTime.now()))
                .orElseThrow(InvalidLinkCodeException::new);
        // Un compte Telegram ne peut etre lie qu'a un seul client E-Bank
        repository.findByChatId(chatId)
                .filter(old -> !old.getId().equals(link.getId()))
                .ifPresent(old -> {
                    old.setChatId(null);
                    old.setLinkedAt(null);
                    repository.saveAndFlush(old);
                });
        link.setChatId(chatId);
        link.setLinkedAt(LocalDateTime.now());
        // Le code est a usage unique
        link.setLinkCode(null);
        link.setCodeExpiresAt(null);
        return repository.save(link).getClientId();
    }

    // Telegram : retrouve le client E-Bank a partir du chatId
    @Transactional(readOnly = true)
    public Optional<String> findClientIdByChatId(String chatId) {
        return repository.findByChatId(chatId).map(TelegramLink::getClientId);
    }

    // Angular : supprime la liaison
    public void unlink(String clientId) {
        repository.findByClientId(clientId).ifPresent(repository::delete);
    }

    private TelegramLinkStatusDTO toStatus(TelegramLink link) {
        boolean codeValid = link.getCodeExpiresAt() != null
                && link.getCodeExpiresAt().isAfter(LocalDateTime.now());
        return new TelegramLinkStatusDTO(
                link.getChatId() != null,
                link.getLinkedAt(),
                codeValid ? link.getLinkCode() : null,
                codeValid ? link.getCodeExpiresAt() : null);
    }
}