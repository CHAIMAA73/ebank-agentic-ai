package ma.enset.creditservice.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

// Creation automatique des topics Kafka au demarrage
@Configuration
public class KafkaTopics {

    public static final String CREDIT_CREATED = "credit-requests-created";
    public static final String CREDIT_DECIDED = "credit-requests-decided";

    @Bean
    public NewTopic creditCreatedTopic() {
        return TopicBuilder.name(CREDIT_CREATED).partitions(3).replicas(1).build();
    }

    @Bean
    public NewTopic creditDecidedTopic() {
        return TopicBuilder.name(CREDIT_DECIDED).partitions(3).replicas(1).build();
    }
}