package io.github.santo08.notificationservice.notification;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.santo08.notificationservice.events.ServiceOrderEvent;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final NotificationRepository repository;
    private final MessageComposer composer;

    public NotificationService(NotificationRepository repository, MessageComposer composer) {
        this.repository = repository;
        this.composer = composer;
    }

    /**
     * Idempotent: Kafka delivers at least once, so the same event can arrive twice.
     * The unique event id makes the second delivery a no-op.
     */
    @Transactional
    public void notifyCustomer(ServiceOrderEvent event) {
        if (repository.existsByEventId(event.eventId())) {
            log.info("Skipping duplicate event {}", event.eventId());
            return;
        }
        repository.save(new Notification(event.eventId(), event.accountNumber(), composer.compose(event)));
    }

    @Transactional(readOnly = true)
    public List<Notification> recent(String accountNumber) {
        return accountNumber == null
                ? repository.findAllByOrderByCreatedAtDesc()
                : repository.findByAccountNumberOrderByCreatedAtDesc(accountNumber);
    }
}
