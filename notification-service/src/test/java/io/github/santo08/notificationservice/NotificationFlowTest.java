package io.github.santo08.notificationservice;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Duration;
import java.util.Map;
import java.util.UUID;
import java.util.function.BooleanSupplier;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import io.github.santo08.notificationservice.notification.NotificationRepository;

/** Sends real messages through an in-memory Kafka broker to the running listener. */
@SpringBootTest(properties = {
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "logging.level.org.apache.kafka=WARN"
})
@EmbeddedKafka(partitions = 1, topics = {"service-order-events", "service-order-events.DLT"})
class NotificationFlowTest {

    @Autowired
    KafkaTemplate<String, String> kafka;

    @Autowired
    NotificationRepository notifications;

    @Autowired
    EmbeddedKafkaBroker broker;

    @Test
    void createsOneNotificationEvenWhenAnEventIsDeliveredTwice() throws Exception {
        String eventId = UUID.randomUUID().toString();
        String event = """
                {"eventId": "%s", "orderId": 1, "accountNumber": "100-0042",
                 "serviceAddress": "12 Elm St", "type": "CONNECT", "status": "REQUESTED",
                 "scheduledFor": "2026-12-21", "occurredAt": "2026-12-16T15:00:00Z"}
                """.formatted(eventId);

        kafka.send("service-order-events", "100-0042", event).get();
        kafka.send("service-order-events", "100-0042", event).get();

        waitUntil(() -> notifications.existsByEventId(UUID.fromString(eventId)));
        Thread.sleep(1_000); // give the duplicate time to arrive
        assertThat(notifications.findByAccountNumberOrderByCreatedAtDesc("100-0042"))
                .singleElement()
                .satisfies(n -> assertThat(n.getMessage()).contains("scheduled for Monday, December 21"));
    }

    @Test
    void sendsUnreadableMessagesToTheDeadLetterTopic() {
        Map<String, Object> props = KafkaTestUtils.consumerProps(broker, "dlt-check", false);
        props.put("auto.offset.reset", "earliest");
        try (Consumer<String, String> dlt = new DefaultKafkaConsumerFactory<>(props,
                new StringDeserializer(), new StringDeserializer()).createConsumer()) {
            broker.consumeFromAnEmbeddedTopic(dlt, "service-order-events.DLT");

            kafka.send("service-order-events", "100-0099", "this is not json");

            ConsumerRecord<String, String> parked =
                    KafkaTestUtils.getSingleRecord(dlt, "service-order-events.DLT", Duration.ofSeconds(20));
            assertThat(parked.value()).isEqualTo("this is not json");
            assertThat(parked.key()).isEqualTo("100-0099");
        }
    }

    private static void waitUntil(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.currentTimeMillis() + 15_000;
        while (!condition.getAsBoolean()) {
            assertThat(System.currentTimeMillis()).as("condition not met within 15s").isLessThan(deadline);
            Thread.sleep(100);
        }
    }
}
