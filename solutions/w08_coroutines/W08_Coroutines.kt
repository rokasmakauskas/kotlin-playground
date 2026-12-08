package w08_coroutines

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.supervisorScope
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.TimeoutCancellationException
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/*
 * ============================================================================
 *  WORKSHOP 08 — Coroutines
 * ============================================================================
 *  suspend · launch vs async · withContext & dispatchers · structured concurrency
 *  cancellation · exceptions · timeouts · testing with runTest
 *
 *  runTest uses VIRTUAL time: delay(1_000) finishes instantly, but `currentTime`
 *  moves forward by 1000. That lets us check "did these run in parallel?".
 *
 *  Dispatchers on Android:
 *    Dispatchers.Main    -> UI thread (viewModelScope / lifecycleScope use it)
 *    Dispatchers.IO      -> network, disk, database (blocking calls)
 *    Dispatchers.Default -> heavy CPU work (parsing, sorting big lists)
 * ============================================================================
 */

suspend fun readVin(): String {
    delay(1_000)            // pretend we talk to the car
    return "WVWZZZ1KZAW000001"
}

suspend fun readMileage(): Int {
    delay(1_000)
    return 120_000
}

class LogWriter(private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO) {   // injected -> testable
    suspend fun write(line: String): String = withContext(ioDispatcher) {
        // Blocking work (files, sockets) belongs on IO, never on Main
        "written: $line"
    }
}

class W08_Learn {

    @Test
    fun `L1 suspend functions and virtual time`() = runTest {
        val vin = readVin()                      // suspends, does not block a thread
        assertEquals("WVWZZZ1KZAW000001", vin)
        assertEquals(1_000, currentTime)         // virtual ms passed
    }

    @Test
    fun `L2 sequential vs parallel with async`() = runTest {
        val start = currentTime
        readVin()
        readMileage()
        assertEquals(2_000, currentTime - start)  // one after another

        val parallelStart = currentTime
        val vin = async { readVin() }             // starts now, result later
        val km = async { readMileage() }
        assertEquals("WVWZZZ1KZAW000001", vin.await())
        assertEquals(120_000, km.await())
        assertEquals(1_000, currentTime - parallelStart)  // at the same time
    }

    @Test
    fun `L3 launch is fire-and-forget, returns a Job`() = runTest {
        val log = mutableListOf<String>()
        val job = launch {
            delay(500)
            log += "done"
        }
        log += "launched"                         // runs first, launch didn't block us
        job.join()                                // wait for it
        assertEquals(listOf("launched", "done"), log)
    }

    @Test
    fun `L4 withContext switches thread, dispatchers are injected for tests`() = runTest {
        val writer = LogWriter(StandardTestDispatcher(testScheduler))  // in production: Dispatchers.IO
        assertEquals("written: hello", writer.write("hello"))
    }

    @Test
    fun `L5 structured concurrency - a scope waits for all its children`() = runTest {
        val results = mutableListOf<Int>()
        coroutineScope {
            launch { delay(300); results += 3 }
            launch { delay(100); results += 1 }
        }
        // we get here only after BOTH children finished
        assertEquals(listOf(1, 3), results)
    }

    @Test
    fun `L6 one child fails - siblings are cancelled`() = runTest {
        var siblingFinished = false
        val result = runCatching {
            coroutineScope {
                launch { delay(1_000); siblingFinished = true }
                launch { delay(100); throw IllegalStateException("ECU not responding") }
            }
        }
        assertTrue(result.isFailure)
        assertFalse(siblingFinished)              // cancelled because its sibling failed
    }

    @Test
    fun `L7 supervisorScope - a failing child does not cancel the others`() = runTest {
        var siblingFinished = false
        supervisorScope {
            launch { delay(1_000); siblingFinished = true }
            val failing = async<String> { delay(100); throw IllegalStateException("ABS offline") }
            val error = runCatching { failing.await() }.exceptionOrNull()
            assertEquals("ABS offline", error?.message)
        }
        assertTrue(siblingFinished)
    }

    @Test
    fun `L8 cancellation - delay stops, finally still runs`() = runTest {
        val log = mutableListOf<String>()
        val job = launch {
            try {
                repeat(10) { i ->
                    log += "tick $i"
                    delay(100)                    // a suspension point checks for cancellation
                }
            } finally {
                log += "cleanup"                  // close sockets, files... here
            }
        }
        delay(250)
        job.cancel()                              // e.g. user left the screen
        job.join()
        assertEquals(listOf("tick 0", "tick 1", "tick 2", "cleanup"), log)
    }

    @Test
    fun `L9 timeouts`() = runTest {
        assertNull(withTimeoutOrNull(500) { delay(1_000); "too slow" })
        assertEquals("fast", withTimeoutOrNull(500) { delay(100); "fast" })
        assertFailsWith<TimeoutCancellationException> { withTimeout(500) { delay(1_000) } }
    }
}

/* ============================================================================
 *  PRACTICE — the tests check timing with currentTime, so parallel really matters
 * ============================================================================ */

class FakeCarApi {
    suspend fun readVin(): String { delay(1_000); return "WVWZZZ1KZAW000001" }
    suspend fun readMileage(): Int { delay(1_000); return 120_000 }
    suspend fun readEcuName(address: Int): String { delay(500); return "ECU-$address" }
    suspend fun readSlowValue(): String { delay(5_000); return "slow" }
}

data class VehicleSummary(val vin: String, val mileage: Int)

// E1: Read VIN and mileage IN PARALLEL. Must take 1000 ms, not 2000.
suspend fun readSummary(api: FakeCarApi): VehicleSummary {
    return coroutineScope {
        val vin = async { api.readVin() }
        val mileage = async { api.readMileage() }
        VehicleSummary(vin.await(), mileage.await())
    }
}

// E2: Read the names of all ECUs IN PARALLEL -> map of address to name. Must take 500 ms total.
//     Tip: map { async { ... } }.awaitAll()
suspend fun readAllEcus(api: FakeCarApi, addresses: List<Int>): Map<Int, String> {
    return coroutineScope {
        addresses
            .map { address -> async { address to api.readEcuName(address) } }
            .awaitAll()
            .toMap()
    }
}

// E3: Call readSlowValue() but give up after timeoutMs and return null.
suspend fun readWithTimeout(api: FakeCarApi, timeoutMs: Long): String? {
    return withTimeoutOrNull(timeoutMs) { api.readSlowValue() }
}

// E4: Wrap block() in a Result: success or failure with the exception.
//     BUT: never swallow CancellationException — rethrow it, otherwise cancellation breaks.
//     (That's why `runCatching { }` inside coroutines is dangerous!)
suspend fun <T> safeCall(block: suspend () -> T): Result<T> {
    return try {
        Result.success(block())
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Result.failure(e)
    }
}

// E5: Call block up to `times` times. If it throws, wait and try again.
//     Wait initialDelayMs after the 1st failure, then double it each time (100, 200, 400...).
//     If the last attempt fails, let the exception fly. Don't wait after the last attempt.
suspend fun <T> retryWithBackoff(times: Int, initialDelayMs: Long, block: suspend (attempt: Int) -> T): T {
    var delayMs = initialDelayMs
    for (attempt in 1 until times) {
        try {
            return block(attempt)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            delay(delayMs)
            delayMs *= 2
        }
    }
    return block(times)
}

class W08_Practice {

    @Test
    fun `E1 readSummary in parallel`() = runTest {
        assertEquals(VehicleSummary("WVWZZZ1KZAW000001", 120_000), readSummary(FakeCarApi()))
        assertEquals(1_000, currentTime, "VIN and mileage should be read at the same time")
    }

    @Test
    fun `E2 readAllEcus in parallel`() = runTest {
        val result = readAllEcus(FakeCarApi(), listOf(1, 3, 21))
        assertEquals(mapOf(1 to "ECU-1", 3 to "ECU-3", 21 to "ECU-21"), result)
        assertEquals(500, currentTime, "all ECUs should be read at the same time")
    }

    @Test
    fun `E3 readWithTimeout`() = runTest {
        assertNull(readWithTimeout(FakeCarApi(), 1_000))
        assertEquals(1_000, currentTime)
        assertEquals("slow", readWithTimeout(FakeCarApi(), 10_000))
    }

    @Test
    fun `E4 safeCall wraps errors`() = runTest {
        assertEquals(Result.success(42), safeCall { 42 })
        val failure = safeCall<Int> { throw IllegalStateException("No connection") }
        assertEquals("No connection", failure.exceptionOrNull()?.message)
    }

    @Test
    fun `E4 safeCall does not break cancellation`() = runTest {
        var continuedAfterCancel = false
        val job = launch {
            safeCall { delay(1_000) }
            continuedAfterCancel = true          // must NOT run: the coroutine was cancelled
        }
        delay(100)
        job.cancel()
        job.join()
        assertFalse(continuedAfterCancel)
    }

    @Test
    fun `E5 retryWithBackoff succeeds on 3rd attempt`() = runTest {
        val attempts = mutableListOf<Int>()
        val result = retryWithBackoff(times = 5, initialDelayMs = 100) { attempt ->
            attempts += attempt
            if (attempt < 3) error("fail $attempt")
            "ok"
        }
        assertEquals("ok", result)
        assertEquals(listOf(1, 2, 3), attempts)
        assertEquals(300, currentTime, "waited 100 + 200 ms")
    }

    @Test
    fun `E5 retryWithBackoff gives up`() = runTest {
        var count = 0
        assertFailsWith<IllegalStateException> {
            retryWithBackoff(times = 3, initialDelayMs = 100) { count++; error("always fails") }
        }
        assertEquals(3, count)
        assertEquals(300, currentTime, "waited 100 + 200 ms, no wait after the last attempt")
    }
}
