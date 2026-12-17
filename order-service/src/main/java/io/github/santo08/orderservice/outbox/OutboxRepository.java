package io.github.santo08.orderservice.outbox;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxRepository extends JpaRepository<OutboxMessage, Long> {

    List<OutboxMessage> findTop100ByPublishedAtIsNullOrderByIdAsc();

    long countByPublishedAtIsNull();
}
