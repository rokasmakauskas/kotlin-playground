package w05_special_classes

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

/*
 * ============================================================================
 *  WORKSHOP 05 — data, enum, sealed, object, companion, value classes
 * ============================================================================
 *  data class   -> holds data; free equals / hashCode / toString / copy
 *  enum class   -> a fixed set of single values (each has the same properties)
 *  sealed       -> a fixed set of TYPES; each type can hold different data
 *  object       -> exactly one instance (singleton)
 *  companion    -> "static" members & factory functions inside a class
 *  value class  -> type-safe wrapper with (almost) zero runtime cost
 * ============================================================================
 */

class PlainEcu(val address: Int, val name: String)
data class DataEcu(val address: Int, val name: String)

data class Reading(val sensor: String, val value: Double) {
    var note: String = ""          // declared in the BODY -> ignored by equals/hashCode/toString/copy
}

enum class Gear(val label: String, val isMoving: Boolean) {
    PARK("P", false),
    REVERSE("R", true),
    NEUTRAL("N", false),
    DRIVE("D", true);

    fun display() = "Gear $label"
}

sealed interface ScreenState {
    data object Loading : ScreenState                                // no data -> object
    data class Success(val vehicles: List<String>) : ScreenState      // carries data
    data class Error(val message: String, val canRetry: Boolean) : ScreenState
}

object AppConfig {                                                    // created lazily, only one exists
    var apiUrl = "https://api.example.com"
    const val MAX_RETRIES = 3                                         // compile-time constant
}

class Temperature private constructor(val celsius: Double) {         // constructor hidden
    companion object {
        const val ABSOLUTE_ZERO = -273.15
        fun fromCelsius(c: Double) = Temperature(c)
        fun fromFahrenheit(f: Double) = Temperature((f - 32) * 5 / 9)
    }
}

@JvmInline
value class EcuAddress(val value: Int)

@JvmInline
value class Rpm(val value: Int)

class W05_Learn {

    @Test
    fun `L1 data class gives you equals, toString and copy for free`() {
        assertNotEquals(PlainEcu(1, "Engine"), PlainEcu(1, "Engine"))   // compares references
        assertEquals(DataEcu(1, "Engine"), DataEcu(1, "Engine"))         // compares content

        assertEquals("DataEcu(address=1, name=Engine)", DataEcu(1, "Engine").toString())

        val original = DataEcu(1, "Engine")
        val renamed = original.copy(name = "Motor")                       // new object, original unchanged
        assertEquals(DataEcu(1, "Motor"), renamed)
        assertEquals("Engine", original.name)

        val (address, name) = original                                    // destructuring
        assertEquals(1, address)
        assertEquals("Engine", name)

        assertEquals(1, setOf(DataEcu(1, "Engine"), DataEcu(1, "Engine")).size)   // hashCode works too
    }

    @Test
    fun `L2 only primary constructor properties count in data classes`() {
        val a = Reading("Oil", 3.5).apply { note = "morning" }
        val b = Reading("Oil", 3.5).apply { note = "evening" }
        assertEquals(a, b)     // note is ignored!
    }

    @Test
    fun `L3 enum classes`() {
        assertEquals(4, Gear.entries.size)
        assertEquals(Gear.DRIVE, Gear.valueOf("DRIVE"))
        assertEquals("Gear R", Gear.REVERSE.display())
        assertEquals(listOf("R", "D"), Gear.entries.filter { it.isMoving }.map { it.label })
        assertEquals(0, Gear.PARK.ordinal)
    }

    @Test
    fun `L4 sealed types and exhaustive when`() {
        fun render(state: ScreenState): String = when (state) {
            ScreenState.Loading -> "Spinner"
            is ScreenState.Success -> "${state.vehicles.size} vehicles"   // smart cast to Success
            is ScreenState.Error -> if (state.canRetry) "Retry: ${state.message}" else state.message
            // no `else` needed: the compiler knows every possible type.
            // Add a new type to ScreenState and this `when` stops compiling — that's the point!
        }

        assertEquals("Spinner", render(ScreenState.Loading))
        assertEquals("2 vehicles", render(ScreenState.Success(listOf("Golf", "Polo"))))
        assertEquals("Retry: Timeout", render(ScreenState.Error("Timeout", canRetry = true)))
    }

    @Test
    fun `L5 object is a singleton - careful, its state is shared`() {
        val a = AppConfig
        val b = AppConfig
        assertSame(a, b)

        val before = AppConfig.apiUrl
        a.apiUrl = "https://staging.example.com"
        assertEquals("https://staging.example.com", b.apiUrl)   // changed for EVERYONE
        AppConfig.apiUrl = before                               // global state leaks between tests...
    }

    @Test
    fun `L6 companion object for factories and constants`() {
        val t = Temperature.fromFahrenheit(212.0)
        assertEquals(100.0, t.celsius)
        assertEquals(-273.15, Temperature.ABSOLUTE_ZERO)
        // Temperature(5.0)     // <- compile error: constructor is private
    }

    @Test
    fun `L7 value classes prevent mixing up numbers`() {
        fun readEcu(address: EcuAddress) = "Reading ECU ${address.value}"

        assertEquals("Reading ECU 1", readEcu(EcuAddress(0x01)))
        // readEcu(Rpm(800))        // <- compile error: an Rpm is not an EcuAddress
        // readEcu(1)               // <- compile error: an Int is not an EcuAddress
    }
}

/* ============================================================================
 *  PRACTICE
 * ============================================================================ */

// E1: Make the tests pass by changing ONE word in this declaration.
data class Dtc(val code: String, val description: String)

// E2: Implement requiresImmediateAction(): true for HIGH and CRITICAL, false otherwise.
//     Use `when` WITHOUT an else branch.
enum class FaultSeverity(val color: String) {
    LOW("green"), MEDIUM("yellow"), HIGH("orange"), CRITICAL("red");

    fun requiresImmediateAction(): Boolean {
        return when (this) {
            LOW, MEDIUM -> false
            HIGH, CRITICAL -> true
        }
    }
}

// E3: Return the text for each connection state (exhaustive `when`, no else):
//     Disconnected   -> "Not connected"
//     Connecting(2)  -> "Connecting (attempt 2)..."
//     Connected(vin) -> "Connected to <vin>"
//     Failed(reason) -> "Failed: <reason>"
sealed interface ConnectionState {
    data object Disconnected : ConnectionState
    data class Connecting(val attempt: Int) : ConnectionState
    data class Connected(val vin: String) : ConnectionState
    data class Failed(val reason: String) : ConnectionState
}

fun statusText(state: ConnectionState): String {
    return when (state) {
        ConnectionState.Disconnected -> "Not connected"
        is ConnectionState.Connecting -> "Connecting (attempt ${state.attempt})..."
        is ConnectionState.Connected -> "Connected to ${state.vin}"
        is ConnectionState.Failed -> "Failed: ${state.reason}"
    }
}

// E4: Vin can only be created through Vin.parse().
//     parse() trims, uppercases and returns null when the result is not exactly 17 chars
//     or contains the letters I, O or Q (they are not allowed in VINs).
@ConsistentCopyVisibility // makes copy() private too, so nobody can bypass parse()
data class Vin private constructor(val value: String) {
    companion object {
        fun parse(raw: String): Vin? {
            val clean = raw.trim().uppercase()
            if (clean.length != 17) return null
            if (clean.any { it in "IOQ" }) return null
            return Vin(clean)
        }
    }
}

// E5: A singleton that hands out increasing IDs: 1, 2, 3, ...
object IdGenerator {
    private var last = 0

    fun next(): Int {
        last += 1
        return last
    }
}

class W05_Practice {

    @Test
    fun `E1 Dtc compares by content`() {
        assertEquals(Dtc("P0300", "Misfire"), Dtc("P0300", "Misfire"))
        assertEquals("Dtc(code=P0300, description=Misfire)", Dtc("P0300", "Misfire").toString())
        assertEquals(2, setOf(Dtc("P0300", "Misfire"), Dtc("P0300", "Misfire"), Dtc("P0171", "Lean")).size)
    }

    @Test
    fun `E2 severity`() {
        assertFalse(FaultSeverity.LOW.requiresImmediateAction())
        assertFalse(FaultSeverity.MEDIUM.requiresImmediateAction())
        assertTrue(FaultSeverity.HIGH.requiresImmediateAction())
        assertTrue(FaultSeverity.CRITICAL.requiresImmediateAction())
        assertEquals(listOf("orange", "red"), FaultSeverity.entries.filter { it.requiresImmediateAction() }.map { it.color })
    }

    @Test
    fun `E3 statusText`() {
        assertEquals("Not connected", statusText(ConnectionState.Disconnected))
        assertEquals("Connecting (attempt 2)...", statusText(ConnectionState.Connecting(2)))
        assertEquals("Connected to WVW123", statusText(ConnectionState.Connected("WVW123")))
        assertEquals("Failed: Timeout", statusText(ConnectionState.Failed("Timeout")))
    }

    @Test
    fun `E4 Vin parse`() {
        assertEquals("WVWZZZ1KZAW000001", Vin.parse("  wvwzzz1kzaw000001 ")?.value)
        assertNull(Vin.parse("SHORT"))
        assertNull(Vin.parse("WVWZZZ1KZAW00000I"))   // contains I
        assertNull(Vin.parse("WVWZZZ1KZAW0000001"))  // 18 chars
    }

    @Test
    fun `E5 IdGenerator`() {
        val first = IdGenerator.next()
        val second = IdGenerator.next()
        val third = IdGenerator.next()
        assertEquals(first + 1, second)
        assertEquals(second + 1, third)
    }
}
