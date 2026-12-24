package com.example.retry;

import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import java.util.random.RandomGenerator;

/**
 * Retry amplification, in numbers.
 *
 * <p>When every layer of a call stack retries independently, attempts
 * multiply instead of adding up: {@code attemptsPerLayer ^ layers}.
 * Five layers making three attempts each can send 3^5 = 243 calls to
 * the dependency at the bottom for one original request — exactly when
 * that dependency is already failing under load.
 */
public final class RetryStorm {

    private RetryStorm() {
    }

    /**
     * Simulates a call stack {@code layers} deep where every layer makes
     * up to {@code attemptsPerLayer} attempts and the bottom dependency
     * always fails. Returns how many calls reach the bottom.
     */
    public static long downstreamCalls(int layers, int attemptsPerLayer) {
        if (layers < 1 || attemptsPerLayer < 1) {
            throw new IllegalArgumentException("layers and attemptsPerLayer must be >= 1");
        }
        AtomicLong bottomCalls = new AtomicLong();
        callLayer(layers, attemptsPerLayer, bottomCalls);
        return bottomCalls.get();
    }

    private static void callLayer(int layersLeft, int attemptsPerLayer, AtomicLong bottomCalls) {
        for (int attempt = 0; attempt < attemptsPerLayer; attempt++) {
            if (layersLeft == 1) {
                bottomCalls.incrementAndGet(); // the struggling dependency
            } else {
                callLayer(layersLeft - 1, attemptsPerLayer, bottomCalls);
            }
        }
    }

    /**
     * The fix, part 1: retry at ONE layer only. The other layers make a
     * single attempt and fail fast, so the bottom sees
     * {@code attemptsPerLayer} calls, not {@code attemptsPerLayer ^ layers}.
     */
    public static long downstreamCallsSingleRetryLayer(int layers, int attemptsPerLayer) {
        if (layers < 1 || attemptsPerLayer < 1) {
            throw new IllegalArgumentException("layers and attemptsPerLayer must be >= 1");
        }
        return attemptsPerLayer;
    }

    /**
     * The fix, part 2: capped exponential backoff with full jitter.
     * The wait before retry {@code attempt} (0-based) is a random value in
     * {@code [0, min(cap, base * 2^attempt)]} — random, so clients that
     * failed together do not all come back together.
     */
    public static Duration fullJitterDelay(int attempt, Duration base, Duration cap,
                                           RandomGenerator random) {
        if (attempt < 0) {
            throw new IllegalArgumentException("attempt must be >= 0");
        }
        long ceilingMillis = Math.min(cap.toMillis(), base.toMillis() << Math.min(attempt, 20));
        return Duration.ofMillis(random.nextLong(ceilingMillis + 1));
    }
}
