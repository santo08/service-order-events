package io.github.santo08.orderservice.outbox;

import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Publishes unsent outbox messages in order. Delivery is at-least-once: if the app stops
 * between sending and marking, the message is sent again, so consumers must be idempotent.
 */
@Component
public class OutboxRelay {

    private static final Logger log = LoggerFactory.getLogger(OutboxRelay.class);

    private final OutboxRepository repository;
    private final KafkaTemplate<String, String> kafka;
    private final String topic;

    public OutboxRelay(OutboxRepository repository, KafkaTemplate<String, String> kafka,
                       @Value("${app.events.topic}") String topic) {
        this.repository = repository;
        this.kafka = kafka;
        this.topic = topic;
    }

    @Scheduled(fixedDelayString = "${app.outbox.poll-interval-ms:500}")
    @Transactional
    public void relay() {
        for (OutboxMessage message : repository.findTop100ByPublishedAtIsNullOrderByIdAsc()) {
            try {
                kafka.send(topic, message.getMessageKey(), message.getPayload()).get(10, TimeUnit.SECONDS);
                message.markPublished();
            } catch (Exception e) {
                if (e instanceof InterruptedException) {
                    Thread.currentThread().interrupt();
                }
                log.warn("Kafka unavailable; outbox message {} will be retried", message.getId(), e);
                return; // keep ordering: stop at the first failure and retry on the next run
            }
        }
    }
}
