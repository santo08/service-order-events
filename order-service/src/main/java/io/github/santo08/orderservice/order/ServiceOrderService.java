package io.github.santo08.orderservice.order;

import java.time.LocalDate;
import java.util.List;
import java.util.NoSuchElementException;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import io.github.santo08.orderservice.outbox.Outbox;

/**
 * Changes service orders and records an event for each change in the same transaction
 * (transactional outbox), so an event is never lost or sent for a change that rolled back.
 */
@Service
public class ServiceOrderService {

    private final ServiceOrderRepository orders;
    private final Outbox outbox;

    public ServiceOrderService(ServiceOrderRepository orders, Outbox outbox) {
        this.orders = orders;
        this.outbox = outbox;
    }

    @Transactional
    public ServiceOrder request(String accountNumber, String serviceAddress, ServiceOrderType type, LocalDate scheduledFor) {
        if (orders.existsByAccountNumberAndTypeAndStatus(accountNumber, type, ServiceOrderStatus.REQUESTED)) {
            throw new InvalidTransitionException("Account " + accountNumber + " already has an open " + type + " order");
        }
        ServiceOrder order = orders.save(new ServiceOrder(accountNumber, serviceAddress, type, scheduledFor));
        outbox.record(order.getAccountNumber(), ServiceOrderEvent.of(order));
        return order;
    }

    @Transactional
    public ServiceOrder complete(Long id) {
        ServiceOrder order = get(id);
        order.complete();
        outbox.record(order.getAccountNumber(), ServiceOrderEvent.of(order));
        return order;
    }

    @Transactional
    public ServiceOrder cancel(Long id) {
        ServiceOrder order = get(id);
        order.cancel();
        outbox.record(order.getAccountNumber(), ServiceOrderEvent.of(order));
        return order;
    }

    @Transactional(readOnly = true)
    public List<ServiceOrder> all() {
        return orders.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public ServiceOrder get(Long id) {
        return orders.findById(id).orElseThrow(() -> new NoSuchElementException("Service order " + id + " was not found"));
    }
}
