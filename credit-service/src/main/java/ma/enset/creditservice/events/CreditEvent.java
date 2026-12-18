package ma.enset.creditservice.events;

// Evenement publie dans Kafka a la creation et a la decision d'une demande.
// eventId est unique : il permet au consommateur d'ignorer un evenement deja recu.
public record CreditEvent(
        String eventId,
        String eventType,       // CREDIT_CREATED ou CREDIT_DECIDED
        String reference,
        String clientId,
        Double amount,
        Integer durationMonths,
        String channel,
        String status,
        String decisionReason,
        String decidedBy,
        String occurredAt
) {}