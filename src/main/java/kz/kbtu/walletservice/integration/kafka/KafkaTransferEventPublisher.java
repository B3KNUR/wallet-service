package kz.kbtu.walletservice.integration.kafka;

import kz.kbtu.walletservice.domain.event.TransferCompletedEvent;
import tools.jackson.databind.ObjectMapper;
import kz.kbtu.walletservice.app.TransferEventPublisher;
import kz.kbtu.walletservice.app.config.KafkaTopicProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class KafkaTransferEventPublisher implements TransferEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(KafkaTransferEventPublisher.class);

    private final KafkaTemplate<String, String> kafkaTemplate;
    private final ObjectMapper objectMapper;
    private final KafkaTopicProperties props;

    public KafkaTransferEventPublisher(KafkaTemplate<String, String> kafkaTemplate,
                                       ObjectMapper objectMapper,
                                       KafkaTopicProperties props) {
        this.kafkaTemplate = kafkaTemplate;
        this.objectMapper = objectMapper;
        this.props = props;
    }

    @Override
    public void publish(TransferCompletedEvent event) {
        String key = String.valueOf(event.fromWalletId());

        String value = objectMapper.writeValueAsString(event);

        kafkaTemplate.send(props.transfersTopic(), key, value)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish event {}: {}", event.eventId(), ex.getMessage());
                    }
                    else {
                        log.info("Published event {} to {} partition={} offset={} key={}",
                                event.eventId(),
                                result.getRecordMetadata().topic(),
                                result.getRecordMetadata().partition(),
                                result.getRecordMetadata().offset(),
                                key);
                    }
                });
    }
}
