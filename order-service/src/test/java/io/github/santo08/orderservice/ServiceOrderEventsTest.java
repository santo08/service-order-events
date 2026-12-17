package io.github.santo08.orderservice;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Duration;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/** Runs the service against an in-memory Kafka broker and reads what it publishes. */
@SpringBootTest(properties = {
        "spring.kafka.bootstrap-servers=${spring.embedded.kafka.brokers}",
        "app.outbox.poll-interval-ms=100",
        "logging.level.org.apache.kafka=WARN"
})
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1, topics = "service-order-events")
class ServiceOrderEventsTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    EmbeddedKafkaBroker broker;

    @Autowired
    JsonMapper json;

    Consumer<String, String> consumer;

    @BeforeEach
    void subscribe() {
        Map<String, Object> props = KafkaTestUtils.consumerProps(broker, "test-" + System.nanoTime(), false);
        props.put("auto.offset.reset", "latest");
        consumer = new DefaultKafkaConsumerFactory<>(props, new StringDeserializer(), new StringDeserializer())
                .createConsumer();
        broker.consumeFromAnEmbeddedTopic(consumer, "service-order-events");
    }

    @AfterEach
    void close() {
        consumer.close();
    }

    @Test
    void publishesAnEventForEveryStateChangeKeyedByAccount() throws Exception {
        String created = mvc.perform(post("/api/service-orders").contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"accountNumber": "100-0042", "serviceAddress": "12 Elm St, Kirkwood, MO",
                                 "type": "CONNECT", "scheduledFor": "%s"}
                                """.formatted(LocalDate.now().plusDays(3))))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();

        mvc.perform(post("/api/service-orders/" + id + "/complete")).andExpect(status().isOk());

        List<ConsumerRecord<String, String>> records = poll(2);
        assertThat(records).extracting(ConsumerRecord::key).containsOnly("100-0042");

        JsonNode first = json.readTree(records.get(0).value());
        JsonNode second = json.readTree(records.get(1).value());
        assertThat(first.get("orderId").asLong()).isEqualTo(id);
        assertThat(first.get("status").asString()).isEqualTo("REQUESTED");
        assertThat(second.get("status").asString()).isEqualTo("COMPLETED");
        assertThat(first.get("eventId").asString()).isNotEqualTo(second.get("eventId").asString());
    }

    @Test
    void rejectsASecondOpenOrderOfTheSameType() throws Exception {
        String body = """
                {"accountNumber": "100-0077", "serviceAddress": "5 Oak Ave", "type": "DISCONNECT", "scheduledFor": "%s"}
                """.formatted(LocalDate.now());
        mvc.perform(post("/api/service-orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());

        mvc.perform(post("/api/service-orders").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Account 100-0077 already has an open DISCONNECT order"));
    }

    private List<ConsumerRecord<String, String>> poll(int expected) {
        List<ConsumerRecord<String, String>> received = new ArrayList<>();
        long deadline = System.currentTimeMillis() + 15_000;
        while (received.size() < expected && System.currentTimeMillis() < deadline) {
            consumer.poll(Duration.ofMillis(200)).forEach(received::add);
        }
        assertThat(received).hasSize(expected);
        return received;
    }
}
