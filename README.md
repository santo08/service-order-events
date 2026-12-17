# Service Order Events

[![CI](https://github.com/santo08/service-order-events/actions/workflows/ci.yml/badge.svg)](https://github.com/santo08/service-order-events/actions/workflows/ci.yml)
![Java 17](https://img.shields.io/badge/Java-17-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot 4](https://img.shields.io/badge/Spring_Boot-4-6DB33F?logo=springboot&logoColor=white)
![Apache Kafka](https://img.shields.io/badge/Apache_Kafka-4-231F20?logo=apachekafka&logoColor=white)

Two Spring Boot microservices that coordinate utility field work through Apache Kafka. The **order service** takes connect, disconnect and transfer requests; the **notification service** turns every change into a customer message. The interesting part is the reliability between them: no lost events, no duplicate notifications, and bad messages that never block the queue.

## How it works

```mermaid
sequenceDiagram
    participant Client
    participant Order as order-service
    participant DB as Orders DB
    participant Relay as Outbox relay
    participant Kafka as Kafka topic<br/>service-order-events
    participant Notify as notification-service
    participant DLT as service-order-events.DLT

    Client->>Order: POST /api/service-orders
    Order->>DB: save order + outbox row (one transaction)
    Relay->>DB: read unsent rows in order
    Relay->>Kafka: publish (key = account number)
    Relay->>DB: mark sent
    Kafka->>Notify: deliver event (at least once)
    Notify->>Notify: skip if eventId already seen
    Notify-->>DLT: unreadable message, or 3 failed attempts
```

## Reliability patterns

| Problem | Pattern | Where |
| --- | --- | --- |
| A crash between saving an order and publishing its event loses the event | **Transactional outbox**: the event is written in the same database transaction as the order, then relayed to Kafka | `order-service` `Outbox`, `OutboxRelay` |
| Events for one account arrive out of order | **Partition by key**: the account number is the Kafka key, so one account's events stay on one partition | `OutboxRelay` |
| Kafka redelivers a message and the customer gets two texts | **Idempotent consumer**: a unique `eventId` makes the second delivery a no-op | `NotificationService` |
| One bad message blocks every message behind it | **Retry, then dead-letter topic**: two retries with back-off, then the message is parked; unparseable JSON skips the retries | `KafkaErrorHandlingConfig` |
| An order is completed after it was cancelled | **State machine in the domain** with optimistic locking (`@Version`) | `ServiceOrder` |

## Run it

```bash
docker compose up --build
```

Request a connection, then complete it:

```bash
curl -X POST localhost:8081/api/service-orders -H 'Content-Type: application/json' \
  -d '{"accountNumber": "100-0042", "serviceAddress": "12 Elm St, Kirkwood, MO", "type": "CONNECT", "scheduledFor": "2026-12-21"}'

curl -X POST localhost:8081/api/service-orders/1/complete
```

Then read what the customer was told:

```bash
curl 'localhost:8082/api/notifications?accountNumber=100-0042'
```

```json
[
  {"accountNumber": "100-0042", "message": "Done: we finished the order to connect electric service at 12 Elm St, Kirkwood, MO."},
  {"accountNumber": "100-0042", "message": "We received your request to connect electric service at 12 Elm St, Kirkwood, MO. A crew is scheduled for Monday, December 21."}
]
```

## Tests

```bash
./mvnw verify
```

The integration tests start an in-memory Kafka broker (`@EmbeddedKafka`), so they need no Docker:

- **order-service:** each state change publishes one event, keyed by account, with a fresh `eventId`; a second open order of the same type is rejected with 409.
- **notification-service:** the same event delivered twice creates one notification; a message that is not JSON lands on the dead-letter topic with its original key.
- Unit tests cover the order state machine and the customer message wording.

## Project layout

```
order-service/          REST API, domain, transactional outbox, Kafka producer
notification-service/   Kafka consumer, idempotency, dead-letter handling, REST read API
docker-compose.yml      Kafka (KRaft mode, no ZooKeeper) and both services
```

## Next steps

- Replace the polling relay with change data capture (Debezium) for lower latency
- Schema registry with Avro to version the event contract
- Testcontainers with a real Kafka broker and PostgreSQL
- Metrics on consumer lag and dead-letter volume

## License

[MIT](LICENSE)
