package io.github.santo08.notificationservice.notification;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

import org.springframework.stereotype.Component;

import io.github.santo08.notificationservice.events.ServiceOrderEvent;

/** Turns a service order event into the text a customer would receive. */
@Component
public class MessageComposer {

    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("EEEE, MMMM d", Locale.US);

    public String compose(ServiceOrderEvent e) {
        String work = switch (e.type()) {
            case "CONNECT" -> "connect electric service";
            case "DISCONNECT" -> "disconnect electric service";
            case "TRANSFER" -> "transfer electric service";
            default -> "work on your service";
        };
        return switch (e.status()) {
            case "REQUESTED" -> "We received your request to %s at %s. A crew is scheduled for %s."
                    .formatted(work, e.serviceAddress(), DATE.format(e.scheduledFor()));
            case "COMPLETED" -> "Done: we finished the order to %s at %s.".formatted(work, e.serviceAddress());
            case "CANCELLED" -> "Your order to %s at %s was cancelled. Call us if this is unexpected."
                    .formatted(work, e.serviceAddress());
            default -> "Your service order %d changed to %s.".formatted(e.orderId(), e.status());
        };
    }
}
