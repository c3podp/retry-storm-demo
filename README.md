# Retry Storm Demo

Companion demo for Bite-Size Java Day 47: **One Request Became 243: The Retry Storm**.

When every layer of a call stack retries independently, attempts multiply:
five layers making three attempts each can send 3^5 = 243 calls to the
dependency at the bottom for one original request — exactly when that
dependency is already failing under load.

## What the tests prove

- `downstreamCalls(5, 3) == 243` — the amplification, simulated layer by layer
- `downstreamCalls(3, 3) == 27`
- Retrying at one layer only caps the bottom at 3 calls, whatever the depth
- Full-jitter backoff always lands inside `[0, min(cap, base * 2^attempt)]`

## The fix

1. Retry at **one layer** — usually the one closest to the failing dependency.
   Every other layer fails fast.
2. Space retries with **capped exponential backoff + full jitter**, so clients
   that failed together don't all come back together.
3. Put an explicit **timeout** on every remote call, and a **retry budget**
   (or circuit breaker) so retries can't exceed a small share of traffic.

## Run

```bash
./gradlew test
```

Requires JDK 25 (Gradle toolchain will provision it).

Reference: AWS Builder Center, "Exponential Backoff and Jitter: Timeouts and
Retries on AWS" (8 Dec 2026) — the 3^5 = 243 worked example.
