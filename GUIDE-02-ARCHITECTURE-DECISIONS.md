# GUIDE-02: Architecture Decisions

This guide explains the major design choices in the Real-time Notification Engine and the tradeoffs behind each one.

## 1. Why Kafka Instead Of Direct REST Calls

### Decision

Use Kafka as the communication backbone between services instead of calling each worker service directly over REST.

### Why

Notifications are high-volume, bursty, and asynchronous. A producer should accept a request quickly, persist/publish it, and return without waiting for email, SMS, or push delivery to finish.

### Pros

- Kafka decouples producers from consumers.
- Workers can process messages at their own speed.
- If a worker is down, Kafka retains messages until it comes back.
- Multiple consumers can scale horizontally using partitions and consumer groups.
- Delivery pipelines become easier to observe through offsets, lag, and topic metrics.
- Temporary spikes do not immediately overload downstream services.

### Cons

- More infrastructure to run and monitor.
- Event schemas must be managed carefully.
- Debugging is different from tracing a single REST request.
- Consumers must handle duplicate events and retry behavior correctly.

### Alternative: REST API Calls

The producer could call `/send-email`, `/send-sms`, or `/send-push` endpoints directly.

Pros:

- Simpler for small projects.
- Easier to understand request/response flow.
- No broker setup required.

Cons:

- Producer becomes tightly coupled to worker availability.
- Slow email/SMS providers can delay the original request.
- Failures require manual retry logic.
- Scaling becomes harder during traffic bursts.
- A downstream outage can cascade back to the producer.

### Interview Summary

Kafka is preferred because notification delivery is asynchronous, high-volume, and failure-prone. REST is better for immediate synchronous queries, not for durable background delivery workflows.

## 2. Why Kafka Instead Of RabbitMQ

### Decision

Use Kafka rather than RabbitMQ for the notification event pipeline.

### Why

Kafka is designed for durable event streams, high throughput, replayability, and consumer-group based scaling. A notification system benefits from retaining event history and replaying events for tracking, debugging, or new consumers.

### Pros

- High throughput for large event volumes.
- Topics are append-only logs, so events can be replayed.
- Multiple independent consumer groups can read the same topic.
- Partitions allow horizontal scaling.
- Strong ecosystem for stream processing, monitoring, and event pipelines.

### Cons

- Operationally heavier than RabbitMQ.
- Ordering is only guaranteed within a partition.
- Requires careful partition-key design.
- Not as simple for command-style routing.

### Alternative: RabbitMQ

RabbitMQ is a message broker focused on queues, routing patterns, and acknowledgements.

Pros:

- Great for task queues and command dispatching.
- Flexible routing with exchanges.
- Often simpler for low or moderate throughput.
- Mature acknowledgement and dead-letter patterns.

Cons:

- Replay is not a core strength.
- High-throughput event streaming is less natural.
- Multiple independent consumers of the same historical stream are harder.

### Interview Summary

RabbitMQ is excellent for work queues. Kafka is better when the system needs scalable event streaming, replay, independent consumers, and long-lived event history.

## 3. Why Redis Instead Of MySQL For Deduplication

### Decision

Use Redis keys such as `notif:sent:{id}` with a 24-hour TTL for deduplication.

### Why

Deduplication is a fast existence check. Redis is optimized for in-memory key lookups and TTL expiration, which makes it ideal for detecting duplicate notification IDs.

### Pros

- Extremely fast `SETNX` or existence checks.
- TTL automatically removes old deduplication keys.
- Reduces write load on MySQL.
- Keeps deduplication logic simple.
- Avoids permanent storage growth for temporary idempotency records.

### Cons

- Redis is a separate dependency.
- Memory sizing matters.
- If Redis is flushed or unavailable, duplicate protection can be affected.
- Redis persistence settings must be chosen carefully.

### Alternative: MySQL Deduplication Table

Store processed notification IDs in MySQL with a unique constraint.

Pros:

- Strong persistence.
- Familiar SQL queries.
- Unique constraints provide hard duplicate protection.

Cons:

- Higher latency for each lookup/write.
- Cleanup jobs are needed for old records.
- High-volume traffic can create database pressure.
- Deduplication records may grow quickly.

### Interview Summary

Redis is better for temporary high-speed idempotency. MySQL is better for permanent audit data. In this project, tracking belongs in MySQL, while duplicate suppression belongs in Redis.

## 4. Why Microservices Instead Of Monolith

### Decision

Split the system into producer, router, channel workers, and tracking service.

### Why

Each part has different scaling and failure characteristics. Email delivery, SMS delivery, push delivery, routing, and tracking should be independently deployable and scalable.

### Pros

- Email, SMS, and push workers can scale independently.
- A failure in one channel does not stop other channels.
- Each service has a focused responsibility.
- Teams can own separate services.
- Easier to introduce new channels later.
- Kafka topics define clean boundaries.

### Cons

- More services to deploy and monitor.
- Distributed tracing and logs become important.
- Configuration management is more complex.
- Network and broker failures must be handled.
- Local development requires more infrastructure.

### Alternative: Monolith

Build producer, router, workers, retry, and tracking in one Spring Boot app.

Pros:

- Simpler deployment.
- Easier local development.
- One codebase and one runtime.
- Easier debugging for small teams.

Cons:

- Scaling one channel means scaling the entire app.
- One failure can affect everything.
- Code can become tightly coupled.
- Harder to evolve into separate pipelines later.

### Interview Summary

Microservices are justified because notification channels scale and fail differently. A monolith is acceptable for an MVP, but this architecture is better for high-volume production behavior.

## 5. Why Exponential Backoff: 1 Minute, 5 Minutes, 30 Minutes

### Decision

Retry failed delivery attempts with increasing delay: 1 minute, then 5 minutes, then 30 minutes.

### Why

Most provider failures are temporary: rate limits, network timeouts, service throttling, or short outages. Immediate retries can make the problem worse. Backoff gives the provider time to recover.

### Pros

- Reduces pressure on failing providers.
- Prevents retry storms.
- Gives transient failures a chance to recover.
- Keeps retry behavior predictable.
- Protects Kafka consumers from tight retry loops.

### Cons

- Some notifications are delayed.
- Long retry windows may not suit urgent notifications.
- More state and scheduling complexity if delays are implemented outside blocking retry.
- Requires clear observability to know messages are waiting.

### Alternative: Fixed Retry Delay

Retry every 1 minute.

Pros:

- Simple to implement.
- Predictable schedule.

Cons:

- Can overload a failing downstream service.
- Does not adapt to longer outages.
- Wastes resources when failures are persistent.

### Alternative: No Retry

Fail immediately and send to dead letter.

Pros:

- Simple.
- No delayed processing.

Cons:

- Too many recoverable failures become permanent failures.
- Delivery success rate drops.
- Manual recovery increases.

### Interview Summary

Exponential backoff is used because retries should be polite. It improves success rates without hammering unstable downstream providers.

## 6. Why Dead Letter Queue Matters

### Decision

After retry exhaustion, publish failed events to `notification.dead-letter`.

### Why

Some failures are not transient: invalid recipient, malformed payload, unsupported channel, or provider rejection. These should not block the main consumer forever.

### Pros

- Keeps main topics moving.
- Preserves failed messages for investigation.
- Enables manual or automated replay.
- Makes failure rates measurable.
- Helps tracking-service record permanent failures.
- Prevents poison messages from repeatedly crashing consumers.

### Cons

- Requires monitoring and operational ownership.
- DLQ messages still need a recovery process.
- Sensitive payloads must be handled carefully.
- Replaying without fixing root cause can repeat failures.

### Alternative: Drop Failed Messages

Do not store failed messages after retries.

Pros:

- Very simple.
- No extra topic or storage.

Cons:

- Lost audit trail.
- No replay.
- Hard to debug customer complaints.
- Tracking becomes incomplete.

### Alternative: Store Failures Only In MySQL

Save failed messages to a database table instead of a Kafka topic.

Pros:

- Easy querying.
- Useful for admin dashboards.

Cons:

- Less natural for replay into Kafka consumers.
- Database can become a bottleneck.
- Requires custom retry tooling.

### Interview Summary

A DLQ protects the system from poison messages and gives operations a place to inspect, track, and recover failed notifications.

## 7. Overall Design Tradeoff

This architecture chooses durability, scalability, and fault tolerance over minimal infrastructure.

Best fit:

- High-volume notification workloads.
- Multiple delivery channels.
- Asynchronous processing.
- Retry and audit requirements.
- Independent scaling of services.

Less ideal for:

- Very small projects.
- One-off notification tools.
- Systems where every response must be synchronous.
- Teams without Kafka/Redis operational experience.

## 8. Final Interview Pitch

The project uses Kafka for durable asynchronous event flow, Redis for fast temporary deduplication, MySQL for persistent tracking, microservices for independent scaling, exponential backoff for controlled retries, and a dead letter queue for failure isolation and recovery.
