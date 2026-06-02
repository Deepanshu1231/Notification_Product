# GUIDE-05: Scenario-Based Q&A

## 1. Kafka is down when producer receives a request. What do you do?

Return a controlled error or persist the request as pending and retry publishing later. Check broker health, network connectivity, bootstrap server config, and producer logs.

## 2. Email worker is down for 30 minutes. What happens?

Kafka retains messages. Consumer lag increases for `email-worker-group`. When the worker returns, it resumes from committed offsets.

## 3. User receives duplicate notifications. How do you debug?

Check Redis dedup keys, notification IDs, router logs, Kafka redelivery, offset commits, and whether workers are idempotent. Verify `SET NX EX` style atomic deduplication.

## 4. Tracking shows delivered but user says not received. What could be wrong?

The worker may mark delivery after simulated success, while the external provider may still fail later. Real systems need provider callbacks or delivery receipts.

## 5. DLQ count suddenly increases. What do you check?

Inspect payloads, provider errors, retry logs, schema changes, recipient formats, recent deployments, and whether one channel has a provider outage.

## 6. Consumer lag keeps growing. What is the plan?

Measure processing time, increase consumer instances, increase partitions if needed, reduce blocking calls, tune batch settings, and check downstream bottlenecks.

## 7. Redis memory is full. What happens?

Redis may evict keys or reject writes depending on policy. Deduplication can weaken. Increase memory, tune TTL, clean key patterns, and monitor evictions.

## 8. MySQL is down for tracking-service. What happens?

Tracking consumers cannot save records. Depending on error handling, messages may be retried or redelivered. Restore MySQL and ensure offsets are not committed before saving.

## 9. A Kafka message has invalid JSON. What should happen?

The consumer should log the error and route the bad message to a dead letter topic. Invalid payloads should not block a partition forever.

## 10. A notification has an unsupported channel. What should router do?

Reject it early or send it to DLQ with a clear failure reason. Tracking should record it as failed.

## 11. Worker retries are making the provider worse. What do you change?

Increase backoff, add circuit breaker logic, reduce concurrency, apply rate limits, and pause the consumer if the provider is severely degraded.

## 12. Only one partition is overloaded. Why?

The message key may be skewed. If many events use the same key, they go to one partition. Review key strategy and partition distribution.

## 13. A deployment causes rebalancing every few seconds. What do you check?

Check consumer crashes, heartbeat timeouts, max poll interval, long processing, resource exhaustion, and Kubernetes liveness probe settings.

## 14. How do you replay DLQ messages?

Fix the root cause first. Then read DLQ messages, validate them, and republish them to the correct original topic with safeguards against duplicate delivery.

## 15. Producer succeeds but router never sees messages. What do you check?

Check topic name, bootstrap server, producer logs, consumer group, offsets, ACLs, serialization, and whether messages are in the expected topic.

## 16. Router routes to email topic but worker does not process. What do you check?

Check email worker group lag, topic partitions, consumer config, deserializer, application logs, and whether the worker is subscribed to `notification.email`.

## 17. Tracking API is slow. How do you improve it?

Add indexes on `notificationId`, `userId`, and `status`. Use pagination for user queries. Avoid returning huge result sets.

## 18. Stats endpoint is expensive. What can you do?

Cache stats briefly, maintain counters, or query indexed status columns. For very high volume, use aggregated tables.

## 19. A user sends the same request twice with different IDs. Will Redis catch it?

No, if deduplication is based only on notification ID. Use an idempotency key from the client if duplicate business requests must be detected.

## 20. Kafka topic has too few partitions. What is the impact?

Consumer parallelism is limited. More worker instances than partitions will sit idle within the same group.

## 21. Kafka topic has too many partitions. What is the risk?

More partitions increase broker overhead, file handles, metadata, and rebalance cost. Choose partitions based on expected throughput.

## 22. Worker processes message but crashes before committing offset. What happens?

Kafka redelivers the message after restart or rebalance. This is at-least-once behavior and requires idempotent processing.

## 23. Worker commits offset before sending notification and then crashes. What happens?

The message may be lost from that consumer group's processing. Commit after successful processing to avoid this.

## 24. How do you handle poison messages?

Detect repeated failure, stop retrying after a limit, send to DLQ, and alert. Do not allow poison messages to block healthy traffic.

## 25. How do you debug missing tracking records?

Check tracking-service logs, Kafka group lag, MySQL connectivity, message payload field names, dead-letter consumption, and repository saves.

## 26. How do you recover from accidental Redis flush?

Accept that deduplication memory is lost. Monitor duplicate risk, keep processing, and rely on durable tracking to audit outcomes.

## 27. How do you prevent schema changes from breaking consumers?

Use versioned events, backward-compatible fields, contract tests, and staged deployments. Avoid renaming required fields without migration.

## 28. What if SMS provider rate-limits requests?

Slow the consumer, add rate limiting, use exponential backoff, and send exhausted failures to DLQ. Track provider-specific errors.

## 29. How do you know the system is healthy?

Check producer success rate, Kafka broker health, consumer lag, Redis latency, MySQL writes, worker failure rate, retry count, and DLQ count.

## 30. What is the safest recovery plan after a bad deployment?

Rollback the service, stop affected consumers if needed, inspect DLQ, verify offsets, fix data/schema issues, replay only validated messages, and monitor lag until normal.
