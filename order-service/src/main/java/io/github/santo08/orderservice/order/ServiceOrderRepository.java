package io.github.santo08.orderservice.order;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ServiceOrderRepository extends JpaRepository<ServiceOrder, Long> {

    boolean existsByAccountNumberAndTypeAndStatus(String accountNumber, ServiceOrderType type, ServiceOrderStatus status);

    List<ServiceOrder> findAllByOrderByCreatedAtDesc();
}
