package ma.enset.creditservice.events;

import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import tools.jackson.databind.json.JsonMapper;

// Envoie l'evenement dans Kafka seulement APRES l'enregistrement en base (commit)
@Component
public class CreditEventPublisher {

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final JsonMapper jsonMapper;

    public CreditEventPublisher(KafkaTemplate<String, String> kafkaTemplate, JsonMapper jsonMapper) {
        this.kafkaTemplate = kafkaTemplate;
        this.jsonMapper = jsonMapper;
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(CreditEvent event) {
        String topic = "CREDIT_CREATED".equals(event.eventType())
                ? KafkaTopics.CREDIT_CREATED
                : KafkaTopics.CREDIT_DECIDED;
        String json = jsonMapper.writeValueAsString(event);
        // Cle Kafka = reference de la demande
        kafkaTemplate.send(topic, event.reference(), json)
                .whenComplete((result, error) -> {
                    if (error != null) {
                        System.err.println("Echec d'envoi Kafka (" + topic + ") : " + error.getMessage());
                    } else {
                        System.out.println("Evenement " + event.eventType() + " publie dans "
                                + topic + " pour " + event.reference());
                    }
                });
    }
}