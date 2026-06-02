# GUIDE-04: Redis And Microservices Q&A

## Redis Questions

## 1. What is Redis?

Redis is an in-memory data store commonly used for caching, counters, distributed locks, rate limits, and short-lived state.

## 2. Why is Redis used in this project?

Redis is used for deduplication. The router stores keys like `notif:sent:{id}` so the same notification is not routed repeatedly within the TTL window.

## 3. What is TTL?

TTL means time to live. It tells Redis to automatically delete a key after a configured time, such as 24 hours.

## 4. Why use a 24-hour TTL?

It protects against duplicate requests during a practical time window without storing deduplication records forever.

## 5. Why not store deduplication in MySQL?

MySQL is durable but slower for high-volume temporary existence checks. Redis is faster and automatically expires keys.

## 6. What Redis command is useful for deduplication?

`SET key value NX EX seconds` is useful because it creates the key only if it does not already exist and sets an expiration in one operation.

## 7. What does idempotency mean?

Idempotency means processing the same request multiple times produces the same final result. Deduplication helps the router stay idempotent.

## 8. What happens if Redis is down?

The router may not be able to safely deduplicate. Depending on design, it can fail closed, fail open, or temporarily use another fallback.

## 9. What is fail closed?

Fail closed means reject or pause processing when Redis is unavailable. This avoids duplicates but may delay notifications.

## 10. What is fail open?

Fail open means continue processing without Redis. This preserves availability but increases duplicate risk.

## 11. Can Redis lose data?

Yes, depending on persistence configuration and failures. For deduplication, limited loss may be acceptable because keys are temporary.

## 12. What is Redis persistence?

Redis can persist data using RDB snapshots or AOF logs. Persistence improves recovery but can add operational cost.

## 13. Why is Redis fast?

Redis stores data in memory and uses efficient data structures. Simple key lookups are extremely fast.

## 14. What key pattern is used?

The project uses a namespaced pattern: `notif:sent:{notificationId}`. Namespacing keeps keys readable and avoids collisions.

## 15. How do you monitor Redis?

Monitor memory usage, evictions, latency, connected clients, command rate, key count, and failed connections.

## 16. What is eviction?

Eviction happens when Redis removes keys due to memory pressure. For deduplication, unexpected eviction can allow duplicates.

## 17. What Redis data type is used here?

A simple string key is enough. The value can be a marker such as `true` or the timestamp.

## 18. How do you prevent race conditions in deduplication?

Use atomic commands such as `SET NX EX`. Do not do separate `GET` then `SET` because two consumers could pass the check at the same time.

## 19. What is Redis Cluster?

Redis Cluster shards keys across nodes for scalability and availability. It is useful when one Redis instance is not enough.

## 20. What is the main Redis risk in this project?

The main risk is treating Redis deduplication as permanent truth. It is temporary protection, while MySQL tracking remains the durable audit record.

## Microservices Questions

## 1. What is a microservice?

A microservice is a small independently deployable service focused on one business capability.

## 2. Why use microservices here?

Notification channels scale and fail differently. Email, SMS, push, routing, and tracking can be separated cleanly.

## 3. What is service responsibility?

Each service should own one clear job. The producer accepts requests, router routes events, workers deliver, and tracking records outcomes.

## 4. What is loose coupling?

Loose coupling means services do not depend heavily on each other's internal code or availability. Kafka topics provide loose coupling here.

## 5. What is high cohesion?

High cohesion means related logic stays together. Email delivery logic belongs in the email worker, not in the producer.

## 6. What is independent scaling?

It means scaling only the service that needs more capacity. If email traffic grows, scale email workers without scaling SMS workers.

## 7. What is independent deployment?

It means updating one service without redeploying the entire system. A push-worker fix should not require redeploying the producer.

## 8. What is a distributed system failure?

It is a failure caused by network, broker, database, cache, or service boundaries. Microservices must expect partial failures.

## 9. Why are health checks important?

Health checks show whether a service can accept traffic and whether dependencies like Kafka, Redis, or MySQL are reachable.

## 10. What is observability?

Observability means logs, metrics, and traces that explain what the system is doing and why failures happened.

## 11. What is the database-per-service idea?

Each service owns its data and schema. In this project, tracking-service owns tracking records, while producer owns accepted event records.

## 12. Why avoid shared database writes?

Shared writes couple services and make schema changes risky. Services should communicate through APIs or events.

## 13. What is eventual consistency?

Eventual consistency means data becomes consistent after asynchronous processing completes. Tracking may update after delivery happens, not immediately at request time.

## 14. What is a circuit breaker?

A circuit breaker stops repeated calls to a failing dependency for a period. It protects the system from cascading failures.

## 15. What is a retry storm?

A retry storm happens when many services retry aggressively at the same time, making an outage worse.

## 16. What is a bounded context?

A bounded context is a clear domain boundary. Routing, delivery, and tracking are separate contexts in this system.

## 17. What is contract compatibility?

It means event fields and API responses evolve without breaking consumers. Add optional fields before removing or renaming existing ones.

## 18. What is a common microservices mistake?

Splitting too early without clear boundaries. Microservices add complexity and should be justified by scale, ownership, or failure isolation.

## 19. How do services communicate here?

Most communication is asynchronous through Kafka topics. REST is used for external requests and tracking queries.

## 20. What is the biggest microservices benefit here?

Failure isolation. If SMS delivery is unhealthy, email and push can continue processing.
