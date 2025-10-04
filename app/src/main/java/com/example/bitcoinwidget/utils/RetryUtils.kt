package com.example.bitcoinwidget.utils

import android.util.Log
import kotlinx.coroutines.delay
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException

/**
 * Retry utilities with exponential backoff
 *
 * Implements smart retry logic for API calls:
 * 1. First attempt: immediate
 * 2. Second attempt: wait 1 second
 * 3. Third attempt: wait 2 seconds
 * 4. Fourth attempt: wait 4 seconds
 * ... up to maxDelay
 *
 * Benefits:
 * - Reduces failures from temporary network issues
 * - Avoids hammering servers during outages
 * - Respects rate limits with exponential backoff
 */

/**
 * Retry a suspending function with exponential backoff
 *
 * @param maxAttempts Maximum number of attempts (default: 3)
 * @param initialDelay Initial delay in milliseconds (default: 1000ms = 1s)
 * @param maxDelay Maximum delay in milliseconds (default: 10000ms = 10s)
 * @param factor Multiplier for delay between attempts (default: 2.0 = double each time)
 * @param tag Log tag for debugging
 * @param retryOn Lambda to determine if exception should trigger retry (default: network errors only)
 * @param block The suspending function to retry
 * @return Result of successful execution
 * @throws Exception if all attempts fail
 */
suspend fun <T> retryWithExponentialBackoff(
    maxAttempts: Int = 3,
    initialDelay: Long = 1000,
    maxDelay: Long = 10000,
    factor: Double = 2.0,
    tag: String = "Retry",
    retryOn: (Exception) -> Boolean = ::isRetryableException,
    block: suspend () -> T
): T {
    var currentDelay = initialDelay
    var lastException: Exception? = null

    repeat(maxAttempts - 1) { attempt ->
        try {
            return block()
        } catch (e: Exception) {
            lastException = e

            // Check if we should retry this exception
            if (!retryOn(e)) {
                Log.w(tag, "❌ Non-retryable exception: ${e.javaClass.simpleName}: ${e.message}")
                throw e
            }

            Log.w(tag, "⚠️ Attempt ${attempt + 1}/$maxAttempts failed: ${e.javaClass.simpleName}: ${e.message}")
            Log.d(tag, "⏳ Retrying in ${currentDelay}ms...")

            delay(currentDelay)
            currentDelay = (currentDelay * factor).toLong().coerceAtMost(maxDelay)
        }
    }

    // Last attempt (no delay after this one)
    try {
        return block()
    } catch (e: Exception) {
        Log.e(tag, "❌ All $maxAttempts attempts failed. Last error: ${e.javaClass.simpleName}: ${e.message}")
        throw lastException ?: e
    }
}

/**
 * Determine if an exception should trigger a retry
 *
 * Retryable exceptions (temporary network issues):
 * - SocketTimeoutException: Request timed out
 * - UnknownHostException: DNS lookup failed (offline)
 * - IOException: General network I/O error
 *
 * Non-retryable exceptions (will fail anyway):
 * - IllegalArgumentException: Bad request data
 * - NullPointerException: Programming error
 * - etc.
 */
fun isRetryableException(exception: Exception): Boolean {
    return when (exception) {
        is SocketTimeoutException -> true  // Timeout - might work on retry
        is UnknownHostException -> true    // DNS/offline - might work on retry
        is IOException -> true             // Network error - might work on retry
        else -> false                      // Other errors - won't work on retry
    }
}

/**
 * Retry with linear backoff (simpler, for less critical operations)
 *
 * @param maxAttempts Maximum attempts
 * @param delayMillis Fixed delay between attempts
 * @param tag Log tag
 * @param block Function to retry
 */
suspend fun <T> retryWithLinearBackoff(
    maxAttempts: Int = 3,
    delayMillis: Long = 1000,
    tag: String = "Retry",
    block: suspend () -> T
): T {
    return retryWithExponentialBackoff(
        maxAttempts = maxAttempts,
        initialDelay = delayMillis,
        maxDelay = delayMillis,
        factor = 1.0, // No multiplication = linear
        tag = tag,
        block = block
    )
}

/**
 * Retry with custom backoff strategy
 *
 * @param attempts List of delays in milliseconds for each retry
 *                 Example: listOf(500, 1000, 2000) = 3 attempts with custom delays
 * @param tag Log tag
 * @param block Function to retry
 */
suspend fun <T> retryWithCustomBackoff(
    attempts: List<Long>,
    tag: String = "Retry",
    block: suspend () -> T
): T {
    var lastException: Exception? = null

    attempts.forEachIndexed { index, delayMs ->
        try {
            return block()
        } catch (e: Exception) {
            lastException = e
            if (index < attempts.size - 1) { // Don't delay after last attempt
                Log.w(tag, "⚠️ Attempt ${index + 1}/${attempts.size} failed, retrying in ${delayMs}ms")
                delay(delayMs)
            }
        }
    }

    Log.e(tag, "❌ All ${attempts.size} attempts failed")
    throw lastException ?: Exception("All retry attempts failed")
}

/**
 * Execute with timeout and retry
 *
 * Combines timeout with exponential backoff retry
 * Useful for API calls that might hang
 */
suspend fun <T> executeWithTimeoutAndRetry(
    timeoutMillis: Long = 15000,
    maxAttempts: Int = 3,
    tag: String = "TimeoutRetry",
    block: suspend () -> T
): T {
    return retryWithExponentialBackoff(
        maxAttempts = maxAttempts,
        tag = tag
    ) {
        kotlinx.coroutines.withTimeout(timeoutMillis) {
            block()
        }
    }
}
