package com.example.retry;

import org.junit.jupiter.api.Test;

import java.time.Duration;
import java.util.Random;
import java.util.random.RandomGenerator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RetryStormTest {

    @Test
    void fiveLayersThreeAttemptsEachIs243Calls() {
        // The AWS worked example: 3^5 = 243x load on the bottom dependency.
        assertEquals(243, RetryStorm.downstreamCalls(5, 3));
    }

    @Test
    void threeLayersThreeAttemptsEachIs27Calls() {
        assertEquals(27, RetryStorm.downstreamCalls(3, 3));
    }

    @Test
    void oneLayerIsJustItsAttempts() {
        assertEquals(3, RetryStorm.downstreamCalls(1, 3));
    }

    @Test
    void retryingAtOneLayerOnlyCapsTheAmplification() {
        assertEquals(3, RetryStorm.downstreamCallsSingleRetryLayer(5, 3));
    }

    @Test
    void fullJitterStaysInsideTheBackoffWindow() {
        RandomGenerator random = new Random(42L);
        Duration base = Duration.ofMillis(100);
        Duration cap = Duration.ofSeconds(2);
        for (int attempt = 0; attempt < 10; attempt++) {
            long ceiling = Math.min(cap.toMillis(), base.toMillis() << attempt);
            for (int i = 0; i < 200; i++) {
                Duration delay = RetryStorm.fullJitterDelay(attempt, base, cap, random);
                assertTrue(!delay.isNegative() && delay.toMillis() <= ceiling,
                        "delay " + delay + " outside [0, " + ceiling + "ms] at attempt " + attempt);
            }
        }
    }
}
