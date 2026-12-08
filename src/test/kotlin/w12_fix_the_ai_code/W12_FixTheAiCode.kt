package w12_fix_the_ai_code

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

/*
 * ============================================================================
 *  WORKSHOP 12 — Code review: fix the AI-generated code
 * ============================================================================
 *  Every function below "looks fine" and compiles. Every one has a bug that
 *  AI assistants produce all the time. The tests show the expected behavior.
 *
 *  For each one, before fixing:
 *    1. Read the test. What does it expect?
 *    2. Run it. Read the error message carefully.
 *    3. Explain the bug out loud (to a colleague / rubber duck).
 *    4. Fix it with the smallest clean change.
 *
 *  Review checklist to take home:
 *   □ any !!                         □ first() / single() / getValue() on maybe-empty data
 *   □ integer division, empty lists  □ modifying a collection while looping over it
 *   □ mutable objects inside state   □ GlobalScope / runBlocking / swallowed exceptions
 *   □ hardcoded dispatchers          □ public MutableStateFlow / MutableList
 * ============================================================================
 */

data class EcuInfo(val address: Int, val name: String?)

data class Fault(val code: String, val timestamp: Long)

// B1: Label for an ECU in the list. Name can be missing in old cars -> "UNKNOWN (0x09)"
fun ecuLabel(ecu: EcuInfo): String {
    return ecu.name!!.uppercase() + " (0x%02X)".format(ecu.address)
}

// B2: Average battery voltage in volts from millivolt readings. Empty list -> null
fun averageVoltage(millivolts: List<Int>): Double? {
    return (millivolts.sum() / millivolts.size / 1000).toDouble()
}

// B3: Return the most recent fault (largest timestamp), or null when there are none.
fun latestFault(faults: List<Fault>): Fault? {
    return faults.sortedBy { it.timestamp }.first()
}

// B4: Remove all network (U...) codes from the list, in place.
fun removeNetworkCodes(codes: MutableList<String>) {
    for (code in codes) {
        if (code.startsWith("U")) codes.remove(code)
    }
}

// B5: State holder for a list of live readings. The UI collects `state` — every
//     addReading() must produce a new emission so the UI redraws.
data class ReadingsState(
    val readings: MutableList<Double> = mutableListOf(),
)

class ReadingsHolder {
    private val _state = MutableStateFlow(ReadingsState())
    val state: StateFlow<ReadingsState> = _state.asStateFlow()

    fun addReading(value: Double) {
        _state.value.readings.add(value)
    }
}

// B6: Upload a report in the background. The caller passes the scope that owns the work
//     (in the app: viewModelScope), so the work is cancelled when the screen closes.
class ReportUploader(private val scope: CoroutineScope) {
    var uploaded = false
        private set

    @OptIn(DelicateCoroutinesApi::class)
    fun upload() {
        GlobalScope.launch {
            delay(1_000)       // pretend network call
            uploaded = true
        }
    }
}

class W12_Practice {

    @Test
    fun `B1 ecuLabel handles missing names`() {
        assertEquals("ENGINE (0x01)", ecuLabel(EcuInfo(0x01, "Engine")))
        assertEquals("UNKNOWN (0x09)", ecuLabel(EcuInfo(0x09, null)))
    }

    @Test
    fun `B2 averageVoltage`() {
        assertEquals(12.5, averageVoltage(listOf(12_400, 12_600)))
        assertEquals(12.45, averageVoltage(listOf(12_400, 12_500)))
        assertNull(averageVoltage(emptyList()))
    }

    @Test
    fun `B3 latestFault`() {
        val faults = listOf(Fault("P0300", 100), Fault("P0171", 300), Fault("U0100", 200))
        assertEquals("P0171", latestFault(faults)?.code)
        assertNull(latestFault(emptyList()))
    }

    @Test
    fun `B4 removeNetworkCodes`() {
        val codes = mutableListOf("P0300", "U0100", "U0121", "B1000", "U0155")
        removeNetworkCodes(codes)
        assertEquals(listOf("P0300", "B1000"), codes)
    }

    @Test
    fun `B5 every reading reaches the UI`() = runTest {
        val holder = ReadingsHolder()
        val emissions = mutableListOf<ReadingsState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { holder.state.toList(emissions) }

        holder.addReading(12.1)
        holder.addReading(12.4)

        assertEquals(3, emissions.size, "initial state + one emission per reading")
        assertEquals(listOf(12.1, 12.4), holder.state.value.readings)
        assertTrue(emissions.first().readings.isEmpty(), "old states must not change")
    }

    @Test
    fun `B6 upload runs in the given scope`() = runTest {
        val uploader = ReportUploader(this)    // the test scope plays the role of viewModelScope
        uploader.upload()
        advanceUntilIdle()
        assertTrue(uploader.uploaded, "work should run (and be testable) in the scope we passed in")
    }
}
