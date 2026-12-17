package io.github.santo08.notificationservice.events;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/**
 * The consumer's own view of the order-service event. Services share the message contract,
 * not code, so each can be deployed on its own.
 */
public record ServiceOrderEvent(
        UUID eventId,
        Long orderId,
        String accountNumber,
        String serviceAddress,
        String type,
        String status,
        LocalDate scheduledFor,
        Instant occurredAt) {
}
