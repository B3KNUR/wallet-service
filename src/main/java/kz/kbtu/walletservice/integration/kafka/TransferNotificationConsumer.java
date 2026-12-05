package kz.kbtu.walletservice.integration.kafka;

import jakarta.transaction.Transactional;
import kz.kbtu.walletservice.domain.event.TransferCompletedEvent;
import kz.kbtu.walletservice.persistence.ProcessedEventEntity;
import kz.kbtu.walletservice.persistence.ProcessedEventRepository;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;
import tools.jackson.databind.ObjectMapper;

import java.time.Instant;

@Component
public class TransferNotificationConsumer {

    private static final Logger log = LoggerFactory.getLogger(TransferNotificationConsumer.class);

    private final ObjectMapper objectMapper;
    private final ProcessedEventRepository processedEvents;

    public TransferNotificationConsumer(ObjectMapper objectMapper,
                                        ProcessedEventRepository processedEvents) {
        this.objectMapper = objectMapper;
        this.processedEvents = processedEvents;
    }

    @KafkaListener(topics = "${app.kafka.transfers-topic}",
            groupId = "${app.kafka.notifications-group}")
    @Transactional
    public void onTransferCompleted(ConsumerRecord<String, String> record) {
        TransferCompletedEvent event =
                objectMapper.readValue(record.value(), TransferCompletedEvent.class);

        if (processedEvents.existsById(event.eventId())) {
            log.info("Duplicate event {} skipped", event.eventId());
            return;
        }

        log.info("NOTIFICATION: wallet {} sent {} {} to wallet {} (partition={}, offset={}, key={})",
                event.fromWalletId(), event.amount(), event.currency(), event.toWalletId(),
                record.partition(), record.offset(), record.key());

        processedEvents.save(new ProcessedEventEntity(event.eventId(), Instant.now()));
    }
}
