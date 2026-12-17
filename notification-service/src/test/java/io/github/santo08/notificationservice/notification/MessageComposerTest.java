package io.github.santo08.notificationservice.notification;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import io.github.santo08.notificationservice.events.ServiceOrderEvent;

class MessageComposerTest {

    private final MessageComposer composer = new MessageComposer();

    private ServiceOrderEvent event(String type, String status) {
        return new ServiceOrderEvent(UUID.randomUUID(), 7L, "100-0001", "1200 Market St", type, status,
                LocalDate.of(2026, 12, 21), Instant.now());
    }

    @Test
    void tellsTheCustomerWhenTheCrewIsScheduled() {
        assertThat(composer.compose(event("CONNECT", "REQUESTED")))
                .isEqualTo("We received your request to connect electric service at 1200 Market St. "
                        + "A crew is scheduled for Monday, December 21.");
    }

    @Test
    void confirmsCompletionAndCancellation() {
        assertThat(composer.compose(event("DISCONNECT", "COMPLETED")))
                .startsWith("Done: we finished the order to disconnect electric service");
        assertThat(composer.compose(event("TRANSFER", "CANCELLED")))
                .contains("transfer electric service").contains("was cancelled");
    }
}
