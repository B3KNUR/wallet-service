package kz.kbtu.walletservice.integration.kafka;

import kz.kbtu.walletservice.app.config.KafkaTopicProperties;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.FixedBackOff;

@Configuration
public class KafkaTopicConfig {

    @Bean
    public NewTopic transfersTopic(KafkaTopicProperties props) {
        return TopicBuilder.name(props.transfersTopic())
                .partitions(props.partitions()).replicas(1).build();
    }

    @Bean
    public NewTopic transfersDltTopic(KafkaTopicProperties props) {
        return TopicBuilder.name(props.transfersDltTopic())
                .partitions(props.partitions()).replicas(1).build();
    }

    @Bean
    public DefaultErrorHandler kafkaErrorHandler(KafkaTemplate<String, String> kafkaTemplate,
                                                 KafkaTopicProperties props) {
        DeadLetterPublishingRecoverer recoverer = new DeadLetterPublishingRecoverer(
                kafkaTemplate,
                (record, ex) -> new TopicPartition(props.transfersDltTopic(), record.partition()));

        FixedBackOff backOff = new FixedBackOff(
                props.retryInterval().toMillis(), props.retryAttempts());

        return new DefaultErrorHandler(recoverer, backOff);
    }
}