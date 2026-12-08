package w02_null_safety

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/*
 * ============================================================================
 *  WORKSHOP 02 — Null safety
 * ============================================================================
 *  String vs String? · safe call ?. · Elvis ?: · smart casts · why !! is a smell
 *  let · safe cast as? · lateinit vs lazy · filterNotNull / mapNotNull
 *
 *  The #1 rule: if you write !!, you are telling the compiler
 *  "I promise this is never null — crash the app if I'm wrong".
 * ============================================================================
 */

data class Ecu(val name: String, val softwareVersion: String?)
data class Car(val model: String, val engineEcu: Ecu?)
data class Driver(val name: String, val car: Car?)

class W02_Learn {

    @Test
    fun `L1 nullable and non-null types are different types`() {
        val vin: String = "WVWZZZ1KZAW000001"
        // val broken: String = null          // <- compile error: String can never be null

        var nickname: String? = null          // the ? means "may be null"
        // nickname.length                    // <- compile error: you must handle null first
        nickname = "Golfie"

        assertEquals(17, vin.length)
        assertEquals("Golfie", nickname)
    }

    @Test
    fun `L2 safe call returns null instead of crashing`() {
        val withEcu = Driver("Ana", Car("Golf", Ecu("Engine", "0042")))
        val noCar = Driver("Tom", car = null)

        // Each ?. stops the chain and returns null if the left side is null
        assertEquals("0042", withEcu.car?.engineEcu?.softwareVersion)
        assertNull(noCar.car?.engineEcu?.softwareVersion)
    }

    @Test
    fun `L3 Elvis gives a default when the left side is null`() {
        val noCar = Driver("Tom", car = null)

        val model = noCar.car?.model ?: "No car"
        assertEquals("No car", model)

        // Elvis also works with return / throw — great for early exits
        fun requireModel(driver: Driver): String {
            val car = driver.car ?: return "Driver ${driver.name} has no car"
            return car.model
        }
        assertEquals("Driver Tom has no car", requireModel(noCar))
    }

    @Test
    fun `L4 smart cast - after a null check the compiler knows it is not null`() {
        val maybeName: String? = "ABS"

        if (maybeName != null) {
            // Inside here maybeName is treated as String, no ?. needed
            assertEquals(3, maybeName.length)
        }

        // Smart casts do NOT work on mutable class properties (another thread could change them).
        // Fix: copy to a local val first:   val ecu = this.ecu ?: return
    }

    @Test
    fun `L5 !! throws NullPointerException - the app crashes`() {
        val swVersion: String? = null

        assertFailsWith<NullPointerException> {
            swVersion!!.length
        }
        // AI tools love !!. Every !! in a code review deserves the question "why can't this be null?"
    }

    @Test
    fun `L6 let runs a block only when the value is not null`() {
        val ecu: Ecu? = Ecu("Gearbox", null)
        var printed = ""

        ecu?.let { printed = "Found ${it.name}" }
        assertEquals("Found Gearbox", printed)

        // let also transforms: null stays null
        val upper: String? = ecu?.softwareVersion?.let { it.uppercase() }
        assertNull(upper)
    }

    @Test
    fun `L7 safe conversions return null instead of throwing`() {
        assertEquals(42, "42".toIntOrNull())
        assertNull("4x2".toIntOrNull())            // "4x2".toInt() would THROW

        val something: Any = "text"
        val asNumber: Int? = something as? Int     // safe cast, `as Int` would throw
        assertNull(asNumber)
    }

    @Test
    fun `L8 lateinit vs lazy`() {
        class Screen {
            // lateinit: "I will set this before I use it" (vars only, non-null, not primitives)
            lateinit var title: String

            fun isReady() = ::title.isInitialized

            // lazy: computed on first access, then cached (vals only)
            var loads = 0
            val config: String by lazy { loads++; "loaded" }
        }

        val screen = Screen()
        assertFailsWith<UninitializedPropertyAccessException> { screen.title.length }
        screen.title = "Diagnostics"
        assertTrue(screen.isReady())
        assertEquals("Diagnostics", screen.title)
        assertEquals(0, screen.loads)
        screen.config; screen.config; screen.config
        assertEquals(1, screen.loads)     // the lazy block ran only once

        assertEquals("loaded", screen.config)
        assertEquals("loaded", screen.config)
        assertEquals("loaded", screen.config)

        assertEquals(1, screen.loads)     // the lazy block ran only once

        // Often the simplest choice is just a nullable var: `var title: String? = null`
    }

    @Test
    fun `L9 lists with nulls`() {
        val raw: List<String?> = listOf("12.4", null, "abc", "13.1")

        assertEquals(listOf("12.4", "abc", "13.1"), raw.filterNotNull())
        assertEquals(listOf(12.4, 13.1), raw.mapNotNull { it?.toDoubleOrNull() })
    }
}

/* ============================================================================
 *  PRACTICE — no !! allowed in your solutions :)
 * ============================================================================ */

// E1: Return the length of the name, or 0 when the name is null.
fun nameLength(name: String?): Int {
    return name?.length ?: 0
}

// E2: Return the driver's engine ECU software version, or "unknown" if anything on the way is null.
fun engineSoftwareVersion(driver: Driver?): String {
    return driver?.car?.engineEcu?.softwareVersion ?: "unknown"
}

// E3: Parse a mileage typed by the user. Trim spaces. Return null if it's null, not a number or negative.
//     Tip: toIntOrNull() and takeIf { ... }
fun parseMileage(input: String?): Int? {
    return input?.trim()?.toIntOrNull()?.takeIf { it >= 0 }
}

// E4: An AI wrote this and it crashes. Fix it WITHOUT using !!
//     both names    -> "First Last"
//     only one name -> that name
//     no names      -> "Anonymous"
fun displayName(first: String?, last: String?): String {
    return when {
        first != null && last != null -> "$first $last"
        first != null -> first
        last != null -> last
        else -> "Anonymous"
    }
//    return first!! + " " + last!!
}

// E5: Sum all readings that are valid integers. Ignore nulls and garbage.
fun sumOfValidReadings(readings: List<String?>): Int {
    return readings.filter { reading -> reading?.toIntOrNull() != null }.filterNotNull().map { reading -> reading.toInt() }.sum()
}

// E6: The loader is slow (imagine a network call). Make `codes` load only ONCE, on first access.
//     Tip: change the property declaration — look at L8.
var listOfList : List<String> = emptyList()

class FaultCodeCatalog(private val loader: () -> List<String>) {

    val test: List<String> = doSmth()
    val test1: List<String> by lazy { doSmth()  }
    val codes: List<String> by lazy { loader() }
//    val config: String by lazy { loads++; "loaded" }
//    val codes: List<String> get() = loader()

    fun doSmth() : List<String> {
        //do network call
        return emptyList()
    }
}

class W02_Practice {

    @Test
    fun `E1 nameLength`() {
        assertEquals(4, nameLength("Rita"))
        assertEquals(0, nameLength(null))
    }

    @Test
    fun `E2 engineSoftwareVersion`() {
        assertEquals("0042", engineSoftwareVersion(Driver("Ana", Car("Golf", Ecu("Engine", "0042")))))
        assertEquals("unknown", engineSoftwareVersion(Driver("Ana", Car("Golf", Ecu("Engine", null)))))
        assertEquals("unknown", engineSoftwareVersion(Driver("Ana", Car("Golf", null))))
        assertEquals("unknown", engineSoftwareVersion(Driver("Ana", null)))
        assertEquals("unknown", engineSoftwareVersion(null))
    }

    @Test
    fun `E3 parseMileage`() {
        assertEquals(120000, parseMileage("120000"))
        assertEquals(500, parseMileage("  500 "))
        assertNull(parseMileage("12a"))
        assertNull(parseMileage("-5"))
        assertNull(parseMileage(null))
    }

    @Test
    fun `E4 displayName without !!`() {
        assertEquals("Ada Lovelace", displayName("Ada", "Lovelace"))
        assertEquals("Ada", displayName("Ada", null))
        assertEquals("Lovelace", displayName(null, "Lovelace"))
        assertEquals("Anonymous", displayName(null, null))
    }

    @Test
    fun `E5 sumOfValidReadings`() {
        assertEquals(30, sumOfValidReadings(listOf("10", null, "x", "20")))
        assertEquals(0, sumOfValidReadings(emptyList()))
    }

    @Test
    fun `E6 catalog loads only once`() {
        var calls = 0
        val catalog = FaultCodeCatalog { calls++; listOf("P0300", "P0171") }

        assertEquals(0, calls, "should not load before first use")
        repeat(3) { assertEquals(2, catalog.codes.size) }
        assertEquals(1, calls, "loader should run exactly once")
    }
}
