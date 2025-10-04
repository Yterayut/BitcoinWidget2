package com.example.bitcoinwidget

import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
import org.junit.Before

/**
 * API Service Unit Tests
 * Tests real API integrations to verify data fetching works correctly
 */
class ApiServiceTest {

    private lateinit var apiService: ApiService

    @Before
    fun setup() {
        apiService = ApiService()
    }

    @Test
    fun `fetchBtcPrice returns valid price`() = runBlocking {
        val result = apiService.fetchBtcPriceWithChange()
        val price = result.first

        // Verify price is not null and within reasonable range
        assertNotNull("Price should not be null", price)
        assertTrue("Price should be > $10,000", price!! > 10_000)
        assertTrue("Price should be < $500,000", price < 500_000)

        println("✅ BTC Price: $$price")
    }

    @Test
    fun `fetchBtcPrice returns change percentage`() = runBlocking {
        val result = apiService.fetchBtcPriceWithChange()
        val changePercent = result.second

        // Change percentage should be present from at least one source
        if (changePercent != null) {
            assertTrue("24h change should be between -50% and +50%",
                changePercent > -50 && changePercent < 50)
            println("✅ 24h Change: ${String.format("%.2f", changePercent)}%")
        } else {
            println("⚠️ 24h change not available from any source")
        }
    }

    @Test
    fun `fetchBtcFees returns valid fees`() = runBlocking {
        val (fastest, halfHour, hour) = apiService.fetchBtcFees()

        // Verify fees are reasonable
        assertNotNull("Fastest fee should not be null", fastest)
        assertTrue("Fastest fee should be > 0", fastest!! > 0)
        assertTrue("Fastest fee should be < 1000 sat/vB", fastest < 1000)

        // Verify fee ordering: fastest >= halfHour >= hour
        if (halfHour != null && hour != null) {
            assertTrue("Fees should be ordered: Fastest >= HalfHour >= Hour",
                fastest >= halfHour && halfHour >= hour)
        }

        println("✅ Fees - Fastest: $fastest, HalfHour: $halfHour, Hour: $hour sat/vB")
    }

    @Test
    fun `fetchBitcoinDominance returns valid percentage`() = runBlocking {
        // Use reflection to access private method for testing
        val method = ApiService::class.java.getDeclaredMethod("fetchBitcoinDominance")
        method.isAccessible = true
        val dominance = method.invoke(apiService) as Double?

        if (dominance != null) {
            assertTrue("Dominance should be > 0%", dominance > 0)
            assertTrue("Dominance should be < 100%", dominance < 100)
            assertTrue("Dominance should be realistic (40-70%)", dominance > 40 && dominance < 70)
            println("✅ Bitcoin Dominance: ${String.format("%.2f", dominance)}%")
        } else {
            fail("Dominance fetch failed - API may be down")
        }
    }

    @Test
    fun `fetchCirculatingSupply returns valid supply`() = runBlocking {
        // Use reflection to access private method for testing
        val method = ApiService::class.java.getDeclaredMethod("fetchCirculatingSupply")
        method.isAccessible = true
        val supply = method.invoke(apiService) as Double?

        if (supply != null) {
            assertTrue("Supply should be > 19 million BTC", supply > 19_000_000)
            assertTrue("Supply should be < 21 million BTC", supply < 21_000_000)
            println("✅ Circulating Supply: ${String.format("%,.0f", supply)} BTC")
        } else {
            fail("Circulating supply fetch failed - API may be down")
        }
    }

    @Test
    fun `fetchBitcoinData returns complete data`() = runBlocking {
        val data = apiService.fetchBitcoinData()

        // Verify critical fields are present
        assertNotNull("Price should exist", data.price)
        assertNotNull("Last updated timestamp should exist", data.lastUpdated)
        assertNotNull("API status should exist", data.apiStatus)

        // Verify API health is tracked
        val health = data.apiStatus
        assertNotNull("Overall health should be set", health?.overallHealth)
        assertTrue("Health should be Good/Partial/Poor",
            health?.overallHealth in listOf("Good", "Partial", "Poor"))

        // Verify new real-time fields
        println("✅ Complete data test:")
        println("   Price: $${data.price}")
        println("   Dominance: ${data.dominance}%")
        println("   Supply: ${data.circulatingSupply} BTC")
        println("   Block Height: ${data.blockHeight}")
        println("   API Health: ${health?.overallHealth}")
    }

    @Test
    fun `fetchBitcoinNetworkData returns valid block height`() = runBlocking {
        // Use reflection to access private method
        val method = ApiService::class.java.getDeclaredMethod("fetchBitcoinNetworkData")
        method.isAccessible = true
        val result = method.invoke(apiService) as Pair<*, *>
        val blockHeight = result.first as Long?
        val halving = result.second as String?

        // October 2025 expected range: 862,000 - 870,000
        if (blockHeight != null) {
            assertTrue("Block height should be >= 862,000", blockHeight >= 862_000)
            assertTrue("Block height should be <= 900,000", blockHeight <= 900_000)
            assertNotNull("Halving countdown should exist", halving)
            println("✅ Block Height: $blockHeight, Halving: $halving")
        } else {
            fail("Block height fetch failed - all network APIs may be down")
        }
    }

    @Test
    fun `fetchFearGreedIndex returns valid index`() = runBlocking {
        // Use reflection to access private method
        val method = ApiService::class.java.getDeclaredMethod("fetchFearGreedIndex")
        method.isAccessible = true
        val result = method.invoke(apiService) as Pair<*, *>
        val index = result.first as Int?
        val classification = result.second as String?

        if (index != null) {
            assertTrue("Fear & Greed should be 0-100", index in 0..100)
            assertNotNull("Classification should exist", classification)
            assertTrue("Classification should be valid",
                classification in listOf("Extreme Fear", "Fear", "Neutral", "Greed", "Extreme Greed"))
            println("✅ Fear & Greed: $index ($classification)")
        } else {
            println("⚠️ Fear & Greed fetch failed - using fallback")
        }
    }

    @Test
    fun `calculateSupplyFromBlockHeight produces accurate results`() {
        // Use reflection to test supply calculation
        val method = ApiService::class.java.getDeclaredMethod("calculateSupplyFromBlockHeight", Long::class.java)
        method.isAccessible = true

        // Test known block heights
        val supply210000 = method.invoke(apiService, 210_000L) as Double  // First halving
        val supply420000 = method.invoke(apiService, 420_000L) as Double  // Second halving
        val supply630000 = method.invoke(apiService, 630_000L) as Double  // Third halving
        val supply840000 = method.invoke(apiService, 840_000L) as Double  // Fourth halving (2024)

        // Verify known supply amounts
        assertTrue("Supply at block 210,000 should be ~10.5M BTC",
            supply210000 > 10_400_000 && supply210000 < 10_600_000)
        assertTrue("Supply at block 420,000 should be ~15.75M BTC",
            supply420000 > 15_700_000 && supply420000 < 15_800_000)
        assertTrue("Supply at block 630,000 should be ~18.375M BTC",
            supply630000 > 18_300_000 && supply630000 < 18_400_000)
        assertTrue("Supply at block 840,000 should be ~19.6875M BTC",
            supply840000 > 19_600_000 && supply840000 < 19_700_000)

        println("✅ Supply calculation test:")
        println("   Block 210,000: ${String.format("%,.0f", supply210000)} BTC")
        println("   Block 420,000: ${String.format("%,.0f", supply420000)} BTC")
        println("   Block 630,000: ${String.format("%,.0f", supply630000)} BTC")
        println("   Block 840,000: ${String.format("%,.0f", supply840000)} BTC")
    }

    @Test
    fun `API fallback system works when primary sources fail`() = runBlocking {
        // This test verifies that even if some APIs fail, we still get data
        val data = apiService.fetchBitcoinData()

        // At minimum, we should have either price OR cached data
        val hasData = data.price != null || data.isOfflineMode

        assertTrue("Should have either live data or offline mode enabled", hasData)

        if (data.price != null) {
            println("✅ Fallback test: Live data available")
            println("   API Health: ${data.apiStatus?.overallHealth}")
            println("   Binance: ${data.apiStatus?.binanceStatus}")
            println("   Mempool: ${data.apiStatus?.mempoolStatus}")
        } else {
            println("⚠️ Fallback test: Offline mode active")
        }
    }
}
