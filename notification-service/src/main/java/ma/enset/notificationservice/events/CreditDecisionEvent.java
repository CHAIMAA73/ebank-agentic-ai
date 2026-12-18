package ma.enset.notificationservice.events;

// Copie de l'evenement publie par credit-service dans le topic credit-requests-decided
public record CreditDecisionEvent(
        String eventId,
        String eventType,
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