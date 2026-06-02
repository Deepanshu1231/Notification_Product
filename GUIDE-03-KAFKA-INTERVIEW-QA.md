# GUIDE-03: Kafka Interview Q&A

## 1. What is Kafka?

Kafka is a distributed event streaming platform. It stores events in topics and lets producers publish messages while consumers read them asynchronously. In this project, Kafka connects the producer, router, workers, and tracking service.

## 2. What is a Kafka topic?

A topic is a named stream of messages. Examples are `notification.events`, `notification.email`, `notification.sms`, `notification.push`, and `notification.dead-letter`. Producers write to topics and consumers subscribe to them.

## 3. What is a partition?

A partition is an ordered append-only log inside a topic. A topic can have multiple partitions to increase throughput. Ordering is guaranteed only within a single partition.

## 4. Why are partitions important?

Partitions allow parallel processing. If `notification.email` has three partitions, up to three consumers in the same group can process messages at the same time.

## 5. What is a producer?

A producer is an application that writes messages to Kafka. In this project, `event-producer-service` publishes incoming notification requests to `notification.events`.

## 6. What is a consumer?

A consumer reads messages from Kafka. The router consumes `notification.events`, workers consume channel topics, and tracking-service consumes all delivery-related topics.

## 7. What is a consumer group?

A consumer group is a set of consumers that share work from a topic. Each partition is assigned to only one consumer in the same group at a time.

## 8. Why use different consumer groups?

Different groups allow independent processing. For example, `email-worker-group` processes email delivery, while `tracking-service-group` can also read the same email topic for tracking.

## 9. What is an offset?

An offset is the position of a message inside a partition. Kafka uses offsets to know what each consumer group has already processed.

## 10. What is offset commit?

Offset commit records that a consumer group has processed messages up to a certain point. If the service restarts, it resumes from the last committed offset.

## 11. What is at-least-once delivery?

At-least-once means a message will not be lost if the consumer crashes before committing, but it may be processed more than once. This is why idempotency and deduplication matter.

## 12. What is at-most-once delivery?

At-most-once means a message is processed zero or one time. If the consumer commits before processing and then crashes, the message can be lost.

## 13. What is exactly-once delivery?

Exactly-once means Kafka and the application coordinate so records are processed once in a transactional stream-processing flow. It is powerful but complex and does not remove the need to make external side effects, such as sending SMS, idempotent.

## 14. Which delivery model does this project prefer?

The project effectively prefers at-least-once processing plus idempotency. Kafka may redeliver, and Redis deduplication prevents duplicate notification routing.

## 15. What is a dead letter topic?

A dead letter topic stores messages that failed after retries. This project uses `notification.dead-letter` so failed notifications can be tracked, inspected, and replayed later.

## 16. Why not retry forever?

Retrying forever can block partitions and overload downstream providers. After a few controlled retries, the message should move to a DLQ so healthy traffic continues.

## 17. What is consumer lag?

Consumer lag is the difference between the latest offset in a partition and the offset processed by a consumer group. High lag means consumers are falling behind.

## 18. How do you debug consumer lag?

Check topic throughput, consumer instance count, partition count, processing latency, downstream failures, retry delays, and whether rebalancing is happening too often.

## 19. What is rebalancing?

Rebalancing is when Kafka redistributes partitions among consumers in a group. It happens when consumers join, leave, crash, or when partitions change.

## 20. Why can rebalancing be a problem?

During rebalance, consumers may pause briefly. Frequent rebalancing can increase lag and duplicate processing if records were processed but offsets were not committed.

## 21. How does Kafka preserve ordering?

Kafka preserves ordering within a partition. To keep all events for one notification ordered, use `notificationId` as the message key so related events go to the same partition.

## 22. What happens if a consumer crashes?

Kafka detects the missing consumer, rebalances partitions, and another consumer in the same group continues from the last committed offset.

## 23. What happens if Kafka is down?

Producers cannot publish and consumers cannot read. Services should fail gracefully, expose health checks, and retry when Kafka becomes available.

## 24. How does tracking-service consume the same messages as workers?

It uses a different consumer group. Kafka delivers each topic's messages independently to each consumer group, so workers and tracking-service can both read the same topic.

## 25. What Kafka metrics matter most?

Important metrics include consumer lag, message throughput, broker health, under-replicated partitions, failed publishes, retry rate, rebalance frequency, and DLQ message count.
