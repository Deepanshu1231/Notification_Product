# Interview Prep Guide

This guide is written to help Dipanshu explain the notification engine project clearly, confidently, and naturally in interviews.

## Section 1: How To Introduce The Project

### Version 1: 30 Second Recruiter Pitch

"One of my strongest projects is a real-time notification engine. The problem it solves is simple: when millions of users need email, SMS, or push notifications, the system should not slow down, crash, or send duplicates.

I built it using Spring Boot microservices. One service accepts notification requests, another routes them, separate workers send email, SMS, and push messages, and a tracking service records delivery status. The system is designed for scale, so even if millions of notifications come in together, Kafka buffers them and workers process them safely."

### Version 2: 2 Minute Technical Introduction

"My most important project is a production-style real-time notification engine built with Spring Boot microservices, Kafka, Redis, and MySQL.

The system starts with an event producer service. It exposes a REST API where a client can request a notification. Instead of directly calling email, SMS, or push services, it publishes the event to Kafka. I chose Kafka because notification delivery is asynchronous, high-volume, and failure-prone. Kafka gives durability, buffering, and at-least-once delivery.

Then the router service consumes the event, checks Redis for deduplication, and routes it to the correct Kafka topic: email, SMS, or push. Redis is used because deduplication is a fast temporary lookup. I store keys like `notif:sent:{notificationId}` with a 24-hour TTL.

After that, separate worker services consume their own topics. Each worker simulates delivery, has retry logic using Spring Retry, and uses exponential backoff. If delivery still fails after 3 attempts, the event goes to a dead letter topic.

Finally, tracking-service consumes delivery and dead-letter events and stores status in MySQL. So overall, the system is decoupled, scalable, fault-tolerant, and easy to monitor."

### Version 3: 5 Minute Deep Dive Opener

"This project is a distributed notification engine designed around real production problems: high traffic, duplicate events, partial failures, slow downstream providers, and the need to track delivery status.

The first decision I made was to avoid synchronous REST calls between services. If the producer directly called email, SMS, or push APIs, then one slow provider could delay the whole request. Instead, the producer saves the event and publishes it to Kafka. Kafka acts as a durable buffer. If one worker is slow or temporarily down, Kafka keeps unread messages until the consumer catches up.

The second challenge was routing. I created a router service that consumes from `notification.events`, checks if the event was already processed, and then routes it to `notification.email`, `notification.sms`, or `notification.push`. For deduplication, I used Redis because the operation is basically: have I seen this notification ID recently? Redis handles that much faster than MySQL, and TTL automatically clears old keys.

The third challenge was delivery failure. Real email, SMS, and push providers fail because of network issues, rate limits, invalid recipients, or outages. So each worker has retry logic. I used Spring Retry with exponential backoff: 1 minute, 5 minutes, and 30 minutes. The idea is not to retry aggressively and make the provider outage worse.

The fourth challenge was poison messages. If a message keeps failing, it should not block the main pipeline forever. That is why I added a dead letter topic. Failed messages go to `notification.dead-letter`, and tracking-service records them as failed.

The final piece is observability through tracking. Tracking-service consumes channel events and dead-letter events, then stores delivery records in MySQL. That gives a queryable audit trail for notification ID, user ID, channel, recipient, status, and timestamps.

So when I explain this project, I usually say: it is not just six Spring Boot services. It is a small distributed system that handles scale, retries, deduplication, failure isolation, and tracking."

## Section 2: The 15 Most Likely Questions

### 1. "Tell me about your most complex project"

"My most complex project is a real-time notification engine. I built it like a production microservices system where notifications can be sent through email, SMS, or push.

The complexity was not just creating APIs. The real challenge was handling scale and failure. I used Kafka so the system can handle traffic spikes, Redis for deduplication, MySQL for persistence and tracking, and separate worker services for each notification channel. I also added retry logic and a dead letter queue so failed messages do not get lost."

### 2. "Why did you use Kafka instead of REST calls?"

"I used Kafka because notification delivery is asynchronous. If I used REST calls, the producer would have to wait for email, SMS, or push services to respond. That creates tight coupling.

Kafka gives me decoupling, durability, and buffering. If one million events arrive suddenly, Kafka can hold them while workers consume at their own speed. Also, Kafka gives at-least-once delivery, so if a consumer crashes before processing, the message can be read again."

### 3. "What is the role of Redis in your system?"

"Redis is used for deduplication. Before routing a notification, the router checks a Redis key like `notif:sent:{notificationId}`. If the key already exists, it means the event was already processed recently.

I used Redis instead of MySQL because this is a fast temporary lookup. Redis is in-memory and supports TTL, so I can expire deduplication keys after 24 hours automatically."

### 4. "What happens if Redis goes down?"

"If Redis goes down, deduplication becomes risky. The system has two choices: fail closed or fail open.

Fail closed means the router pauses or rejects processing to avoid duplicates. Fail open means the router continues processing, but duplicate notifications may happen. In production, I would prefer fail closed for critical notifications and add monitoring, Redis high availability, and fallback alerts."

### 5. "Explain your retry mechanism"

"Each worker uses Spring Retry with `@Retryable`. If delivery fails, the method is retried up to 3 times using exponential backoff.

The delays are 1 minute, 5 minutes, and 30 minutes. I chose that pattern because provider failures are often temporary. Immediate retries can overload the provider, but waiting gives the provider time to recover. After retries are exhausted, the message goes to the dead letter topic."

### 6. "What is a dead letter queue?"

"A dead letter queue is where failed messages go after all retries are exhausted.

In my project, if an SMS notification fails 3 times, the worker publishes it to `notification.dead-letter`. Tracking-service consumes that topic and records the notification as failed. This prevents one bad message from blocking the main topic forever."

### 7. "How would you scale this system?"

"I would scale it mainly through Kafka partitions and worker instances.

For example, if email traffic increases, I can add more partitions to `notification.email` and run more email-worker instances in the same consumer group. Kafka distributes partitions among workers. I would scale horizontally first because adding more workers is more flexible than just increasing CPU on one machine."

### 8. "What was the hardest problem you faced?"

"The hardest design problem was deduplication. At first, it is tempting to store every processed notification ID in MySQL, but that creates unnecessary database load for something temporary.

I decided Redis was better because deduplication is a short-lived existence check. Using `notif:sent:{notificationId}` with a 24-hour TTL made the system faster and cleaner."

### 9. "Why microservices and not a monolith?"

"I chose microservices because each channel behaves differently. Email may be slow, SMS may be rate-limited, and push may have token failures.

If everything was in one monolith, one channel failure could affect the whole system. With microservices, if the email worker crashes, SMS and push can still work. It also lets me scale only the service that needs more capacity."

### 10. "What would you do differently?"

"If I had more time, I would add Kubernetes deployment, circuit breakers, Prometheus and Grafana monitoring, distributed tracing, and better provider integrations.

Right now the system simulates delivery failures. In production, I would integrate real providers and track callback-based delivery receipts."

### 11. "How do you ensure no notification is lost?"

"I use multiple layers. Kafka persists messages, consumers process with at-least-once behavior, workers retry failed delivery, and final failures go to a dead letter topic.

Also, tracking-service stores delivery status in MySQL, so there is an audit trail. I would not claim exactly-once delivery for external providers, but I designed the system to avoid silent message loss."

### 12. "What is consumer group and why did you use it?"

"A consumer group is a group of consumers that share topic partitions. If a topic has three partitions and I run three worker instances in the same group, each worker can process one partition.

I used consumer groups to scale processing. For example, `sms-worker-group` handles SMS messages, while tracking-service has a separate group so it can also read the same topic independently."

### 13. "How did you test this system?"

"I tested it using Postman for API requests and by checking Kafka topic flow. I also simulated worker failures with a 30% random failure rate so I could verify retry logic and dead-letter behavior.

For automated tests, I used MockMvc for REST APIs and Mockito for service-level routing behavior, so tests do not need real Kafka running."

### 14. "What is the difference between your router service and worker services?"

"The router decides where a notification should go. The workers decide how to deliver it.

So router means routing decision: EMAIL, SMS, or PUSH. Workers mean actual delivery logic, retry, and failure handling. This separation keeps the system clean."

### 15. "If 1 million users place orders simultaneously, how does your system handle it?"

"The producer does not try to send all notifications directly. It publishes events to Kafka. Kafka buffers the events, and workers consume them at their own pace.

If the load is too high, consumer lag may increase, but the system does not crash just because all requests arrived together. Then I can scale workers and partitions to catch up."

## Section 3: Technical Deep Dive Answers

### Component 1: Kafka Setup And Configuration

"In my local setup, services use `bootstrap-servers: localhost:9092` because Kafka is running locally through Docker Compose and exposes port 9092.

For consumers, `auto-offset-reset: earliest` means if the consumer group has no committed offset yet, it starts from the beginning of the topic. That is useful during development and testing because I do not miss old messages when a new consumer group starts.

Unread messages stay in Kafka based on topic retention. If a worker is down, Kafka does not immediately lose the messages. When the worker comes back with the same consumer group, it continues from the last committed offset.

Consumer group rebalancing happens when worker instances join or leave. Kafka redistributes partitions among active consumers. For example, if I add one more SMS worker, Kafka can assign some partitions to the new instance."

### Component 2: Redis Deduplication Logic

"The Redis key format is `notif:sent:{notificationId}`. For example, if the notification ID is `abc123`, the key becomes `notif:sent:abc123`.

The TTL is 24 hours because I do not need to store deduplication data forever. I only need protection against repeated requests in a reasonable window.

Conceptually, `SET NX` means set this key only if it does not already exist. That is important because it makes the check and insert atomic.

The race condition is this: two duplicate events arrive at almost the same time. If I used MySQL or separate GET then SET logic, both could think they are first. Redis `SET NX` handles that atomically, so only one request wins."

### Component 3: Spring Retry With Exponential Backoff

"Spring Retry works through `@Retryable`. When a method throws a configured exception, Spring intercepts the method call and retries it according to the policy.

AOP is required because Spring creates a proxy around the bean. The proxy is what catches the exception and calls the method again. That is also why retryable methods should be called from another Spring bean, not by self-invocation inside the same class.

Exponential backoff means each retry waits longer than the previous one. In simple English, I do not hit the provider again immediately. I give it more breathing room after each failure.

I did not retry immediately 3 times because if the provider is down or rate-limiting, immediate retries make the problem worse. Waiting 1 minute, then 5 minutes, then 30 minutes is more production-friendly."

### Component 4: The Routing Decision

"The router reads the `channel` field from the notification event. If the channel is EMAIL, it publishes to `notification.email`. If it is SMS, it publishes to `notification.sms`. If it is PUSH, it publishes to `notification.push`.

If the channel is unknown, like WHATSAPP, the router should not publish it to any worker topic. In a production setup, I would log it and send it to a dead-letter or invalid-event topic.

The router does not do delivery itself because that would mix responsibilities. Routing is about deciding where the message goes. Delivery is about provider-specific behavior, retries, and failures."

## Section 4: System Design Diagram Description

"On the whiteboard, I would start from the left side with the client or order service.

First, I draw `event-producer-service` on port 8081. I explain that it exposes `POST /api/events/send`, saves the request, and publishes to Kafka topic `notification.events`.

Next, I draw Kafka in the middle as the event backbone. I show the first topic: `notification.events`.

Then I draw `notification-router-service` on port 8082. I connect it to Kafka as a consumer of `notification.events`. Beside it, I draw Redis. I explain that the router checks Redis using the key `notif:sent:{notificationId}` with a 24-hour TTL.

From the router, I draw three arrows back to Kafka topics: `notification.email`, `notification.sms`, and `notification.push`.

Then I draw three worker services: email worker on 8083, SMS worker on 8084, and push worker on 8085. Each worker consumes its own topic. Inside each worker box, I write: simulated delivery, 30% failure rate, 3 retries, exponential backoff.

After that, I draw a dead-letter topic called `notification.dead-letter`. I connect each worker to it and explain that failed messages go there after retries are exhausted.

Finally, I draw `tracking-service` on port 8086. I connect it to the channel topics and the dead-letter topic. Then I draw MySQL and explain that tracking-service saves notification ID, user ID, channel, recipient, status, created time, and updated time.

At the end, I summarize: Kafka gives durability and buffering, Redis prevents duplicates, workers isolate delivery logic, DLQ handles permanent failures, and MySQL gives tracking and audit history."

## Section 5: Numbers To Remember

### Number of microservices: 6

"This matters because each service has a focused responsibility: producer, router, email worker, SMS worker, push worker, and tracking."

### Ports used: 8081 to 8086

"This makes the design easy to explain. Producer is 8081, router is 8082, email is 8083, SMS is 8084, push is 8085, and tracking is 8086."

### Kafka topics: 6

"The key topics are `notification.events`, `notification.email`, `notification.sms`, `notification.push`, `notification.dead-letter`, plus tracking can observe delivery-related topics. The important point is that topics separate stages of the pipeline."

### Redis TTL: 24 hours

"This matters because deduplication should be temporary. I do not want Redis keys to live forever."

### Retry attempts: 3

"Three attempts are enough to handle common transient failures without retrying forever."

### Backoff: 1 minute, 5 minutes, 30 minutes

"These delays show that the retry design is controlled and provider-friendly."

### Failure simulation rate: 30%

"This matters because I intentionally created failures to test retry and dead-letter behavior."

### Consumer groups: 5

"The main consumer groups are router, email worker, SMS worker, push worker, and tracking. Consumer groups allow independent parallel processing."

## Section 6: What Not To Say

### 1. Do not say: "I used Kafka because everyone uses Kafka."

Say instead: "I chose Kafka because the workload is asynchronous, high-volume, and needs durable buffering."

### 2. Do not say: "Kafka guarantees everything exactly once."

Say instead: "Kafka supports strong delivery patterns, but for external side effects I designed around at-least-once delivery and idempotency."

### 3. Do not say: "Redis is my database."

Say instead: "Redis is used for temporary deduplication state. MySQL is used for durable tracking data."

### 4. Do not say: "Retries solve all failures."

Say instead: "Retries help with transient failures. Permanent failures go to a dead letter queue."

### 5. Do not say: "Microservices are always better."

Say instead: "I used microservices here because channels scale and fail independently."

### 6. Do not say: "If Redis goes down, nothing happens."

Say instead: "If Redis goes down, deduplication is affected. I would handle that with fail-closed behavior, Redis HA, and monitoring."

### 7. Do not say: "I did not think about scaling."

Say instead: "I would scale Kafka partitions and worker instances horizontally based on consumer lag."

### 8. Do not say: "The dead letter queue is just for errors."

Say instead: "The DLQ protects the main pipeline from poison messages and gives us a recovery path."

### 9. Do not say: "Tracking is optional."

Say instead: "Tracking is important because notification systems need auditability and user-level status lookup."

### 10. Do not say: "I do not know why I used this design."

Say instead: "The design choices were based on decoupling, durability, failure isolation, and scalability."

## Final Closing Line

"The main thing I would emphasize is that this project is not only about sending notifications. It is about designing a reliable distributed system where messages can be buffered, deduplicated, retried, recovered, and tracked."
