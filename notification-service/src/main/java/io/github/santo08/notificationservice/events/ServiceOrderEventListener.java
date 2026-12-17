package io.github.santo08.notificationservice.events;

import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import io.github.santo08.notificationservice.notification.NotificationService;
import tools.jackson.databind.json.JsonMapper;

@Component
public class ServiceOrderEventListener {

    private final JsonMapper json;
    private final NotificationService notifications;

    public ServiceOrderEventListener(JsonMapper json, NotificationService notifications) {
        this.json = json;
        this.notifications = notifications;
    }

    @KafkaListener(topics = "${app.events.topic}")
    public void onEvent(String payload) {
        ServiceOrderEvent event = json.readValue(payload, ServiceOrderEvent.class);
        if (event.eventId() == null || event.accountNumber() == null) {
            throw new IllegalArgumentException("Event is missing eventId or accountNumber: " + payload);
        }
        notifications.notifyCustomer(event);
    }
}
