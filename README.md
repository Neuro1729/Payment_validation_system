# Payment Event Stream Validator

A Java DSA project that detects duplicate, delayed, out-of-order, and invalid payment events.

## What it uses

- `HashMap` for fast event/payment lookup
- `PriorityQueue` as a min heap for TTL expiry
- Per-payment pending queues for out-of-order events
- A finite state machine for valid/invalid payment transitions
- JUnit tests for duplicates, TTL, state transitions, and out-of-order handling

## Requirements

- Java 17+
- Maven 3.8+

## How to run

Clone the repo and run:

```bash
mvn test
```

Run the simulator:

```bash
mvn exec:java
```

You should see sample events being processed as `VALID`, `PENDING`, `DUPLICATE`, or `INVALID`.

## How it works

Each incoming event goes through this flow:

```text
Incoming event
  -> remove expired data
  -> check duplicate event_id
  -> find payment state
  -> validate with state machine
  -> store as pending if prerequisites are missing
  -> return result
```

Valid payment flow example:

```text
PAYMENT_CREATED -> PAYMENT_AUTHORIZED -> PAYMENT_CAPTURED
CAPTURED -> REFUND_CREATED -> REFUND_COMPLETED
```

Invalid examples:

```text
PAYMENT_CAPTURED before PAYMENT_AUTHORIZED
REFUND_COMPLETED before REFUND_CREATED
PAYMENT_FAILED after PAYMENT_CAPTURED
```

## Project structure

```text
src/main/java/com/example/payment/
  core/        # processor, deduplicator, TTL store, state machine
  model/       # event types and payment states
  simulation/  # CLI simulator

src/test/java/com/example/payment/core/
  # unit tests
```

## GitHub setup

```bash
git init
git add .
git commit -m "Initial payment event validator project"
git branch -M main
git remote add origin <your-github-repo-url>
git push -u origin main
```
