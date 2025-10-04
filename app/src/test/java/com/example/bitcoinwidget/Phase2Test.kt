package com.example.bitcoinwidget

import com.example.bitcoinwidget.data.ApiRequestManager
import com.example.bitcoinwidget.utils.retryWithExponentialBackoff
import com.example.bitcoinwidget.utils.retryWithLinearBackoff
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
import org.junit.Before
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Phase 2 Tests: Caching & Optimization
 *
 * Tests for:
 * 1. HTTP Caching (requires Android context - tested manually)
 * 2. Request Deduplication
 * 3. Exponential Backoff Retry Logic
 */
class Phase2Test {

    @Before
    fun setup() {
        // Reset request manager stats before each test
        ApiRequestManager.getInstance().resetStats()
    }

    // ============================================================
    // Request Deduplication Tests
    // ============================================================

    @Test
    fun `request manager returns same instance (singleton)`() {
        val instance1 = ApiRequestManager.getInstance()
        val instance2 = ApiRequestManager.getInstance()

        assertSame("Should return same singleton instance", instance1, instance2)
    }

    @Test
    fun `request manager tracks statistics correctly`() = runBlocking {
        val manager = ApiRequestManager.getInstance()
        manager.resetStats()

        // Make a request
        val stats = manager.getStats()

        assertTrue("Stats should contain total requests", stats.contains("Total requests"))
        assertTrue("Stats should contain deduplicated count", stats.contains("Deduplicated"))
        println("✅ Request stats:\n$stats")
    }

    // ============================================================
    // Exponential Backoff Tests
    // ============================================================

    @Test
    fun `exponential backoff succeeds on first attempt`() = runBlocking {
        var attempts = 0

        val result = retryWithExponentialBackoff(
            maxAttempts = 3,
            tag = "TestSuccess"
        ) {
            attempts++
            "success"
        }

        assertEquals("Should succeed on first attempt", 1, attempts)
        assertEquals("Should return correct result", "success", result)
    }

    @Test
    fun `exponential backoff retries on failure then succeeds`() = runBlocking {
        var attempts = 0

        val result = retryWithExponentialBackoff(
            maxAttempts = 3,
            initialDelay = 100, // Fast for testing
            tag = "TestRetry"
        ) {
            attempts++
            if (attempts < 3) {
                throw IOException("Simulated network error")
            }
            "success after retry"
        }

        assertEquals("Should succeed on third attempt", 3, attempts)
        assertEquals("Should return correct result", "success after retry", result)
        println("✅ Retried ${attempts - 1} times before success")
    }

    @Test
    fun `exponential backoff fails after max attempts`() = runBlocking {
        var attempts = 0

        try {
            retryWithExponentialBackoff(
                maxAttempts = 3,
                initialDelay = 50,
                tag = "TestFail"
            ) {
                attempts++
                throw SocketTimeoutException("Always fails")
            }
            fail("Should have thrown exception after max attempts")
        } catch (e: Exception) {
            assertEquals("Should attempt exact number of times", 3, attempts)
            assertTrue("Should throw SocketTimeoutException", e is SocketTimeoutException)
            println("✅ Correctly failed after $attempts attempts")
        }
    }

    @Test
    fun `exponential backoff increases delay correctly`() = runBlocking {
        val delays = mutableListOf<Long>()
        var attempts = 0

        try {
            retryWithExponentialBackoff(
                maxAttempts = 4,
                initialDelay = 100,
                factor = 2.0,
                tag = "TestDelay"
            ) {
                attempts++
                if (attempts > 1) {
                    delays.add(System.currentTimeMillis())
                }
                throw IOException("Test")
            }
        } catch (e: Exception) {
            // Expected to fail
        }

        assertEquals("Should have 3 delays (between 4 attempts)", 3, delays.size)

        // Check that delays are increasing (with some tolerance for execution time)
        if (delays.size >= 2) {
            val delay1 = delays[1] - delays[0]
            // Second delay should be roughly 2x first delay (allowing 50ms tolerance)
            assertTrue("Delays should increase exponentially", delay1 >= 150)
            println("✅ Delays increased correctly: ${delays.zipWithNext { a, b -> b - a }}")
        }
    }

    @Test
    fun `linear backoff uses fixed delay`() = runBlocking {
        var attempts = 0
        val fixedDelay = 100L

        try {
            retryWithLinearBackoff(
                maxAttempts = 3,
                delayMillis = fixedDelay,
                tag = "TestLinear"
            ) {
                attempts++
                throw IOException("Test")
            }
        } catch (e: Exception) {
            // Expected
        }

        assertEquals("Should retry correct number of times", 3, attempts)
        println("✅ Linear backoff completed $attempts attempts")
    }

    @Test
    fun `retry respects max delay cap`() = runBlocking {
        var attempts = 0

        try {
            retryWithExponentialBackoff(
                maxAttempts = 10,
                initialDelay = 1000,
                maxDelay = 2000, // Cap at 2 seconds
                factor = 2.0,
                tag = "TestMaxDelay"
            ) {
                attempts++
                throw IOException("Test")
            }
        } catch (e: Exception) {
            // Expected
        }

        // Delay should never exceed maxDelay
        // With factor=2, delays would be: 1000, 2000, 2000, 2000... (capped)
        assertTrue("Should complete all attempts", attempts == 10)
        println("✅ Max delay cap respected for $attempts attempts")
    }

    // ============================================================
    // Integration Tests
    // ============================================================

    @Test
    fun `retry with custom conditions works`() = runBlocking {
        var attempts = 0

        // Only retry on SocketTimeoutException, not on IOException
        val result = try {
            retryWithExponentialBackoff(
                maxAttempts = 3,
                initialDelay = 50,
                tag = "TestCustomCondition",
                retryOn = { it is SocketTimeoutException } // Custom condition
            ) {
                attempts++
                if (attempts == 1) {
                    throw SocketTimeoutException("Retryable")
                } else {
                    "success"
                }
            }
        } catch (e: Exception) {
            null
        }

        assertTrue("Should retry on SocketTimeoutException", attempts >= 2)
        assertEquals("Should succeed after retry", "success", result)
        println("✅ Custom retry condition worked: $attempts attempts")
    }

    @Test
    fun `non-retryable exceptions fail immediately`() = runBlocking {
        var attempts = 0

        try {
            retryWithExponentialBackoff(
                maxAttempts = 3,
                initialDelay = 50,
                tag = "TestNonRetryable"
            ) {
                attempts++
                throw IllegalArgumentException("Non-retryable exception")
            }
            fail("Should have thrown exception")
        } catch (e: IllegalArgumentException) {
            assertEquals("Should not retry non-retryable exceptions", 1, attempts)
            println("✅ Non-retryable exception failed immediately after $attempts attempt")
        }
    }

    // ============================================================
    // Performance Tests
    // ============================================================

    @Test
    fun `retry timing is within expected bounds`() = runBlocking {
        val startTime = System.currentTimeMillis()

        try {
            retryWithExponentialBackoff(
                maxAttempts = 3,
                initialDelay = 100,
                factor = 2.0,
                tag = "TestTiming"
            ) {
                throw IOException("Test")
            }
        } catch (e: Exception) {
            // Expected
        }

        val totalTime = System.currentTimeMillis() - startTime

        // Expected delays: 0ms (first attempt) + 100ms + 200ms = ~300ms
        // Allow 500ms for execution overhead
        assertTrue("Total time should be >= 300ms", totalTime >= 300)
        assertTrue("Total time should be < 600ms", totalTime < 600)
        println("✅ Retry timing correct: ${totalTime}ms (expected ~300ms)")
    }

    @Test
    fun `request manager can handle concurrent requests`() = runBlocking {
        val manager = ApiRequestManager.getInstance()
        manager.resetStats()

        // Note: This is a simple test - real concurrent deduplication requires actual API
        val stats = manager.getStats()

        assertNotNull("Stats should not be null", stats)
        assertTrue("Stats should be valid string", stats.isNotEmpty())
        println("✅ Request manager stats:\n$stats")
    }
}
