package io.github.santo08.orderservice.outbox;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import tools.jackson.databind.json.JsonMapper;

/** Stores events next to the business change; {@link OutboxRelay} sends them to Kafka afterwards. */
@Component
public class Outbox {

    private final OutboxRepository repository;
    private final JsonMapper json;

    public Outbox(OutboxRepository repository, JsonMapper json) {
        this.repository = repository;
        this.json = json;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(String key, Object event) {
        repository.save(new OutboxMessage(key, json.writeValueAsString(event)));
    }
}
