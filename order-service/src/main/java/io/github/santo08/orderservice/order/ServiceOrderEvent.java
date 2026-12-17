package io.github.santo08.orderservice.order;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

/** The message published to Kafka every time a service order changes state. */
public record ServiceOrderEvent(
        UUID eventId,
        Long orderId,
        String accountNumber,
        String serviceAddress,
        ServiceOrderType type,
        ServiceOrderStatus status,
        LocalDate scheduledFor,
        Instant occurredAt) {

    static ServiceOrderEvent of(ServiceOrder order) {
        return new ServiceOrderEvent(UUID.randomUUID(), order.getId(), order.getAccountNumber(),
                order.getServiceAddress(), order.getType(), order.getStatus(), order.getScheduledFor(), Instant.now());
    }
}
