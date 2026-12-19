# SlotSync Performance Benchmarks

## Test Environment

- Java 25
- Spring Boot 4.2.0
- PostgreSQL 17
- Apache JMeter 5.6.3
- Local Windows environment
- Isolated test database: slotsync_test

## Benchmark Results

| Metric | 100 Requests | 1,000 Requests |
|---|---:|---:|
| Concurrent threads | 100 | 100 |
| Average response time | 1,758.07 ms | 517.07 ms |
| Median | 1,937.5 ms | 498.5 ms |
| P95 | 2,564.35 ms | 1,046.9 ms |
| P99 | 2,602.91 ms | 1,224.99 ms |
| Dashboard throughput | 38.11 req/s | 102.85 req/s |
| Successful bookings | 1 | 1 |
| Expected conflicts | 99 | 999 |
| Duplicate bookings | 0 | 0 |
| Unexpected errors | 0% | 0% |

## Methodology

Requests competed for a single available slot using one authenticated test account. A synchronizing timer released groups of requests together.

HTTP 201 and 409 were treated as expected outcomes. PostgreSQL queries independently verified that exactly one reservation was created per benchmark.

## Test Plan

The reusable JMeter plan is booking-load-test.jmx.

Configurable runtime properties:

- threads: Number of concurrent threads.
- ramp: Ramp-up duration in seconds.
- loops: Requests per thread.
- slotId: ID of a fresh, available test slot.
- token: Temporary JWT access token.

## Limitations

These are local contention benchmarks rather than production capacity tests. Most requests were rejected booking attempts, and the results do not represent 1,000 simultaneous users or successful writes. Differences between runs may reflect JVM warm-up and workload characteristics.

## Automated Testing

13 JUnit tests passed, including PostgreSQL integration tests, concurrent booking tests and concurrent idempotency tests.