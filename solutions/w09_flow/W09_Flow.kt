package w09_flow

import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.take
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/*
 * ============================================================================
 *  WORKSHOP 09 — Flow
 * ============================================================================
 *  A Flow is a stream of values over time (live RPM, search input, DB updates).
 *
 *  Flow        -> COLD: does nothing until someone collects; each collector restarts it
 *  StateFlow   -> HOT, always has a current value, new collectors get the latest value
 *                 -> perfect for UI state
 *  SharedFlow  -> HOT, no current value; good for one-time events (show snackbar, navigate)
 * ============================================================================
 */

fun liveRpm(): Flow<Int> = flow {
    for (rpm in listOf(800, 1500, 3000)) {
        delay(100)
        emit(rpm)
    }
}

class W09_Learn {

    @Test
    fun `L1 flows are cold - nothing happens until collect`() = runTest {
        var starts = 0
        val readings = flow {
            starts++
            emit(1); emit(2)
        }
        assertEquals(0, starts)               // just a recipe so far

        assertEquals(listOf(1, 2), readings.toList())
        assertEquals(listOf(1, 2), readings.toList())
        assertEquals(2, starts)               // each collector runs it again
    }

    @Test
    fun `L2 operators look like collection operators`() = runTest {
        val labels = liveRpm()
            .filter { it > 1000 }
            .map { "$it rpm" }
            .toList()

        assertEquals(listOf("1500 rpm", "3000 rpm"), labels)
        assertEquals(300, currentTime)        // 3 x delay(100)

        assertEquals(800, liveRpm().first())
        assertEquals(listOf(800, 1500), liveRpm().take(2).toList())
    }

    @Test
    fun `L3 collect with onEach and launch`() = runTest {
        val seen = mutableListOf<Int>()
        val job = launch {
            liveRpm()
                .onEach { seen += it }        // side effect per value
                .collect { }                  // collect starts it (on Android: in lifecycleScope)
        }
        job.join()
        assertEquals(listOf(800, 1500, 3000), seen)
    }

    @Test
    fun `L4 StateFlow holds the latest value`() = runTest {
        val connected = MutableStateFlow(false)
        assertEquals(false, connected.value)

        connected.value = true
        connected.value = true                // same value again -> NOT re-emitted

        assertEquals(true, connected.first()) // a new collector gets the current value right away
    }

    @Test
    fun `L5 SharedFlow for one-time events`() = runTest {
        val events = MutableSharedFlow<String>()
        val received = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            events.collect { received += it }
        }

        events.emit("Show snackbar: Faults cleared")
        events.emit("Navigate to: Details")
        assertEquals(2, received.size)
        // Unlike StateFlow, a collector that joins LATER does not see old events.
    }

    @Test
    fun `L6 combine merges the latest values of several flows`() = runTest {
        val speed = flowOf(50)
        val rpm = flowOf(2000)
        val text = combine(speed, rpm) { s, r -> "$s km/h @ $r rpm" }.first()
        assertEquals("50 km/h @ 2000 rpm", text)
    }

    @Test
    fun `L7 catch handles errors upstream`() = runTest {
        val unstable = flow {
            emit(1)
            throw IllegalStateException("Bluetooth lost")
        }
        val values = unstable
            .catch { emit(-1) }               // replace the error with a fallback value
            .toList()
        assertEquals(listOf(1, -1), values)
    }
}

/* ============================================================================
 *  PRACTICE
 * ============================================================================ */

// E1: Keep only positive readings and turn them into "<value> rpm"
fun rpmLabels(raw: Flow<Int>): Flow<String> {
    return raw.filter { it > 0 }.map { "$it rpm" }
}

// E2: Emit from, from-1, ..., 1 with 1000 ms delay BEFORE each value. countdown(3) -> 3, 2, 1
fun countdown(from: Int): Flow<Int> {
    return flow {
        for (i in from downTo 1) {
            delay(1_000)
            emit(i)
        }
    }
}

// E3: Combine speed and rpm flows into Dashboard values.
data class Dashboard(val speedKmh: Int, val rpm: Int)

fun dashboard(speed: Flow<Int>, rpm: Flow<Int>): Flow<Dashboard> {
    return combine(speed, rpm) { s, r -> Dashboard(s, r) }
}

// E4: If the upstream flow fails, emit -1 once and complete normally.
fun Flow<Int>.safeReadings(): Flow<Int> {
    return catch { emit(-1) }
}

// E5: Search box: wait until the user stops typing for 300 ms, ignore queries shorter
//     than 2 characters, and don't search the same text twice in a row.
@OptIn(FlowPreview::class)
fun searchQueries(input: Flow<String>): Flow<String> {
    return input
        .debounce(300)
        .filter { it.length >= 2 }
        .distinctUntilChanged()
}

class W09_Practice {

    @Test
    fun `E1 rpmLabels`() = runTest {
        assertEquals(listOf("800 rpm", "2500 rpm"), rpmLabels(flowOf(0, 800, -1, 2500)).toList())
    }

    @Test
    fun `E2 countdown`() = runTest {
        assertEquals(listOf(3, 2, 1), countdown(3).toList())
        assertEquals(3_000, currentTime)
    }

    @Test
    fun `E3 dashboard`() = runTest {
        val speed = MutableStateFlow(0)
        val rpm = MutableStateFlow(800)
        val seen = mutableListOf<Dashboard>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            dashboard(speed, rpm).collect { seen += it }
        }
        speed.value = 30
        rpm.value = 2000
        assertEquals(listOf(Dashboard(0, 800), Dashboard(30, 800), Dashboard(30, 2000)), seen)
    }

    @Test
    fun `E4 safeReadings`() = runTest {
        val broken = flow { emit(5); emit(6); throw IllegalStateException("lost") }
        assertEquals(listOf(5, 6, -1), broken.safeReadings().toList())
        assertEquals(listOf(1, 2), flowOf(1, 2).safeReadings().toList())
    }

    @Test
    fun `E5 searchQueries`() = runTest {
        val typing = flow {
            emit("g"); delay(100)
            emit("go"); delay(100)
            emit("gol"); delay(100)
            emit("golf"); delay(500)     // user paused -> search "golf"
            emit("g"); delay(500)        // too short -> ignored
            emit("golf"); delay(500)     // same as last search -> ignored
            emit("polo"); delay(500)     // -> search "polo"
        }
        assertEquals(listOf("golf", "polo"), searchQueries(typing).toList())
    }
}
