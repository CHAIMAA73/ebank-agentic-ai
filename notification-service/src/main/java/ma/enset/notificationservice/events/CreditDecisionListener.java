package ma.enset.notificationservice.events;

import ma.enset.notificationservice.entities.Notification;
import ma.enset.notificationservice.repositories.NotificationRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

import java.time.LocalDateTime;

// Consomme les decisions de credit et cree une notification pour le client
@Component
public class CreditDecisionListener {

    private final NotificationRepository repository;
    private final JsonMapper jsonMapper;

    public CreditDecisionListener(NotificationRepository repository, JsonMapper jsonMapper) {
        this.repository = repository;
        this.jsonMapper = jsonMapper;
    }

    @KafkaListener(topics = "credit-requests-decided", groupId = "notification-service")
    @Transactional
    public void onDecision(ConsumerRecord<String, String> record) {
        // Un message vide ou illisible est ignore sans bloquer le consommateur
        if (record.value() == null || record.value().isBlank()) {
            System.out.println("Message vide ignore (cle " + record.key() + ")");
            return;
        }
        CreditDecisionEvent event;
        try {
            event = jsonMapper.readValue(record.value(), CreditDecisionEvent.class);
        } catch (JacksonException e) {
            System.out.println("Message illisible ignore (cle " + record.key() + ") : " + e.getMessage());
            return;
        }
        if (event.eventId() == null) {
            System.out.println("Message sans eventId ignore (cle " + record.key() + ")");
            return;
        }

        // Idempotence : un evenement deja traite ne cree pas une 2e notification
        if (repository.existsByEventId(event.eventId())) {
            System.out.println("Evenement " + event.eventId() + " deja traite pour "
                    + event.reference() + " : notification ignoree (doublon)");
            return;
        }

        Notification notification = new Notification();
        notification.setEventId(event.eventId());
        notification.setReference(event.reference());
        notification.setClientId(event.clientId());
        notification.setStatus(event.status());
        notification.setMessage(buildMessage(event));
        notification.setCreatedAt(LocalDateTime.now());
        notification.setRead(false);
        repository.save(notification);

        System.out.println("Notification creee pour " + event.clientId()
                + " (demande " + event.reference() + " : " + event.status() + ")");
    }

    private String buildMessage(CreditDecisionEvent event) {
        String decision = "ACCEPTEE".equals(event.status()) ? "acceptee" : "refusee";
        return "Votre demande de credit " + event.reference() + " a ete " + decision
                + ". Motif : " + event.decisionReason();
    }
}