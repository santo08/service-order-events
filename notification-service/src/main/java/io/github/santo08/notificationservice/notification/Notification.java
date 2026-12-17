package io.github.santo08.notificationservice.notification;

import java.time.Instant;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

@Entity
public class Notification {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    /** The event that caused this notification; unique, so a redelivered event is ignored. */
    @Column(nullable = false, unique = true)
    private UUID eventId;

    @Column(nullable = false)
    private String accountNumber;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(nullable = false)
    private Instant createdAt;

    protected Notification() {
    }

    public Notification(UUID eventId, String accountNumber, String message) {
        this.eventId = eventId;
        this.accountNumber = accountNumber;
        this.message = message;
        this.createdAt = Instant.now();
    }

    public Long getId() { return id; }
    public UUID getEventId() { return eventId; }
    public String getAccountNumber() { return accountNumber; }
    public String getMessage() { return message; }
    public Instant getCreatedAt() { return createdAt; }
}
