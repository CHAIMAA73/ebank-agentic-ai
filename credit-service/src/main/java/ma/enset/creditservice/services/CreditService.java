package ma.enset.creditservice.services;

import ma.enset.creditservice.dto.DashboardDTO;
import ma.enset.creditservice.entities.CreditRequest;
import ma.enset.creditservice.enums.CreditChannel;
import ma.enset.creditservice.enums.CreditStatus;
import ma.enset.creditservice.events.CreditEvent;
import ma.enset.creditservice.exceptions.CreditAlreadyProcessedException;
import ma.enset.creditservice.exceptions.CreditNotFoundException;
import ma.enset.creditservice.repositories.CreditRequestRepository;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class CreditService {

    private final CreditRequestRepository repository;
    private final ApplicationEventPublisher eventPublisher;

    public CreditService(CreditRequestRepository repository, ApplicationEventPublisher eventPublisher) {
        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    // Depot d'une demande (Angular ou Telegram) : reference unique + statut "En attente"
    public CreditRequest create(String clientId, Double amount, Integer durationMonths, CreditChannel channel) {
        CreditRequest credit = new CreditRequest();
        credit.setReference(generateReference());
        credit.setClientId(clientId);
        credit.setAmount(amount);
        credit.setDurationMonths(durationMonths);
        credit.setChannel(channel);
        credit.setStatus(CreditStatus.EN_ATTENTE);
        credit.setCreatedAt(LocalDateTime.now());
        CreditRequest saved = repository.save(credit);
        // Publie dans Kafka apres le commit en base
        eventPublisher.publishEvent(toEvent("CREDIT_CREATED", saved));
        return saved;
    }

    // Decision du conseiller : une demande deja traitee conserve sa decision
    public CreditRequest decide(String reference, boolean accepted, String reason, String decidedBy) {
        CreditRequest credit = findByReference(reference);
        if (credit.getStatus() != CreditStatus.EN_ATTENTE) {
            throw new CreditAlreadyProcessedException(reference, credit.getStatus().name());
        }
        credit.setStatus(accepted ? CreditStatus.ACCEPTEE : CreditStatus.REFUSEE);
        credit.setDecisionReason(reason);
        credit.setDecidedBy(decidedBy);
        credit.setDecidedAt(LocalDateTime.now());
        CreditRequest saved = repository.save(credit);
        eventPublisher.publishEvent(toEvent("CREDIT_DECIDED", saved));
        return saved;
    }

    @Transactional(readOnly = true)
    public CreditRequest findByReference(String reference) {
        return repository.findByReference(reference)
                .orElseThrow(() -> new CreditNotFoundException(reference));
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> findByClient(String clientId) {
        return repository.findByClientIdOrderByCreatedAtDesc(clientId);
    }

    // Toutes les demandes, avec un filtre optionnel sur la periode de depot
    @Transactional(readOnly = true)
    public List<CreditRequest> findAll(LocalDate from, LocalDate to) {
        if (from == null && to == null) {
            return repository.findAllByOrderByCreatedAtDesc();
        }
        LocalDateTime start = (from != null) ? from.atStartOfDay() : LocalDateTime.of(2000, 1, 1, 0, 0);
        LocalDateTime end = (to != null) ? to.plusDays(1).atStartOfDay() : LocalDateTime.now().plusYears(100);
        return repository.findByCreatedAtBetween(start, end);
    }

    // Tableau de bord : compteurs par statut + delai moyen entre depot et decision
    @Transactional(readOnly = true)
    public DashboardDTO dashboard(LocalDate from, LocalDate to) {
        List<CreditRequest> credits = findAll(from, to);
        long pending = credits.stream().filter(c -> c.getStatus() == CreditStatus.EN_ATTENTE).count();
        long accepted = credits.stream().filter(c -> c.getStatus() == CreditStatus.ACCEPTEE).count();
        long rejected = credits.stream().filter(c -> c.getStatus() == CreditStatus.REFUSEE).count();
        Double average = credits.stream()
                .filter(c -> c.getDecidedAt() != null)
                .mapToLong(c -> Duration.between(c.getCreatedAt(), c.getDecidedAt()).toSeconds())
                .average()
                .stream()
                .map(seconds -> Math.round(seconds / 60.0 * 10) / 10.0)
                .boxed()
                .findFirst()
                .orElse(null);
        return new DashboardDTO(pending, accepted, rejected, credits.size(), average);
    }

    private CreditEvent toEvent(String type, CreditRequest c) {
        return new CreditEvent(
                UUID.randomUUID().toString(),
                type,
                c.getReference(),
                c.getClientId(),
                c.getAmount(),
                c.getDurationMonths(),
                c.getChannel().name(),
                c.getStatus().name(),
                c.getDecisionReason(),
                c.getDecidedBy(),
                Instant.now().toString());
    }

    private String generateReference() {
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String suffix = UUID.randomUUID().toString().substring(0, 6).toUpperCase();
        return "CR-" + date + "-" + suffix;
    }
}