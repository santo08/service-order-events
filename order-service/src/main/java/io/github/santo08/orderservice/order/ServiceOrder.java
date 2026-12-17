package io.github.santo08.orderservice.order;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Version;

/** A field-work request against a utility account: connect, disconnect or transfer service. */
@Entity
public class ServiceOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String accountNumber;

    @Column(nullable = false)
    private String serviceAddress;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ServiceOrderType type;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ServiceOrderStatus status;

    @Column(nullable = false)
    private LocalDate scheduledFor;

    @Column(nullable = false)
    private Instant createdAt;

    @Version
    private long version;

    protected ServiceOrder() {
    }

    public ServiceOrder(String accountNumber, String serviceAddress, ServiceOrderType type, LocalDate scheduledFor) {
        this.accountNumber = accountNumber;
        this.serviceAddress = serviceAddress;
        this.type = type;
        this.scheduledFor = scheduledFor;
        this.status = ServiceOrderStatus.REQUESTED;
        this.createdAt = Instant.now();
    }

    public void complete() {
        requireOpen("complete");
        status = ServiceOrderStatus.COMPLETED;
    }

    public void cancel() {
        requireOpen("cancel");
        status = ServiceOrderStatus.CANCELLED;
    }

    private void requireOpen(String action) {
        if (!status.isOpen()) {
            throw new InvalidTransitionException("Cannot " + action + " service order " + id + " because it is " + status);
        }
    }

    public Long getId() { return id; }
    public String getAccountNumber() { return accountNumber; }
    public String getServiceAddress() { return serviceAddress; }
    public ServiceOrderType getType() { return type; }
    public ServiceOrderStatus getStatus() { return status; }
    public LocalDate getScheduledFor() { return scheduledFor; }
    public Instant getCreatedAt() { return createdAt; }
}
