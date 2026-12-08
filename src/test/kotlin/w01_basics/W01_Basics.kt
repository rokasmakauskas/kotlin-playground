package w01_basics

import jdk.internal.net.http.common.Log
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

/*
 * ============================================================================
 *  WORKSHOP 01 — Kotlin foundations
 * ============================================================================
 *  val vs var · types · string templates · if/when as expressions · ranges
 *  default & named arguments · == vs === · Unit / Any / Nothing
 *
 *  W01_Learn    -> green tests. Read them, change values, break them on purpose.
 *  W01_Practice -> red until you replace every TODO() with real code.
 *
 *  Run: click the green ▶ next to a class or a single test.
 * ============================================================================
 */

class W01_Learn {

    var myList = mutableListOf<String>()

    @Test
    fun `L1 val is read-only, var can be reassigned`() {
        val brand = "Volkswagen"
        // brand = "Audi"          // <- uncomment: compile error "Val cannot be reassigned"

        var mileage = 120_000      // underscores make big numbers readable
        mileage += 500

        assertEquals("Volkswagen", brand)
        assertEquals(120_500, mileage)
        // Rule of thumb: always start with val. Switch to var only when you really must.
    }

    @Test
    fun `L2 types are inferred, but you can write them explicitly`() {
        val year = 2019                       // Int
        val engineSize = 2.0                  // Double
        val isElectric = false                // Boolean
        val vin = "WVWZZZ1KZAW000001" // explicit type
        val firstChar: Char = vin.first()
        val bigNumber = 3_000_000_000L        // Long — does not fit into Int

        assertIs<Int>(year)
        assertIs<Double>(engineSize)
        assertIs<Long>(bigNumber)
        assertFalse(isElectric)
        assertEquals('W', firstChar)

        // There is no automatic widening: an Int is not a Long.
        val asLong: Long = year.toLong()
        assertEquals(2019L, asLong)
    }

    @Test
    fun `L3 string templates`() {
        val brand = "Skoda"
        val model = "Octavia"
        val mileage = 87_400

        val text = "$brand $model has ${mileage / 1000}k km"
        assertEquals("Skoda Octavia has 87k km", text)

        // Raw strings: no escaping needed, trimIndent removes the leading spaces
        val json = """
            {"vin": "ABC", "km": $mileage}
        """.trimIndent()
        assertEquals("""{"vin": "ABC", "km": 87400}""", json)
    }

    @Test
    fun `L4 if and when are expressions - they return a value`() {
        val voltage = 12.6

        // No ternary operator in Kotlin — if/else returns a value instead
        val status = if (voltage < 12.0) "Low" else "OK"
        assertEquals("OK", status)

        // when without a subject = a cleaner if/else-if chain
        fun temperatureLabel(celsius: Int): String = when {
            celsius < 0 -> "Freezing"
            celsius in 0..15 -> "Cold"
            celsius in 16..25 -> "Nice"
            else -> "Hot"
        }

        fun temperatureLabelIF(celsius: Int): String {
            return if (celsius < 0) {
                "Freezing"
            } else if (celsius >= 0 && celsius > 15) {
                "Cold"
            } else {
                "Hot"
            }
        }
        assertEquals("Freezing", temperatureLabelIF(-5))
        assertEquals("Nice", temperatureLabel(21))

        // when with a subject, several values in one branch
        fun isMoving(gear: Char) = when (gear) {
            'P', 'N' -> false
            'R', 'D', 'S' -> true
            else -> false
        }
        assertTrue(isMoving('D'))
        assertFalse(isMoving('P'))
        assertTrue(isMoving('S'))
    }

    @Test
    fun `L5 ranges and loops`() {

        val myList1 = listOf(1, 2, 3, 4, 5)
        myList.add("test")

        assertTrue(myList.contains("test"))

        assertEquals(listOf(1, 2, 3, 4, 5), (1..5).toList())        // inclusive
        assertEquals(
            listOf(0, 1, 2),
            (0..3).toList()
        )             // end excluded (same as 0 until 3)
        assertEquals(listOf(10, 8, 6), (10 downTo 6 step 2).toList())
        assertTrue(42 in 1..100)

        val ecus = listOf("Engine", "ABS", "Airbag")
        val lines = mutableListOf<String>()
        for ((index, name) in ecus.withIndex()) {
            lines += "$index: $name"
        }
        assertEquals(listOf("0: Engine", "1: ABS", "2: Airbag"), lines)

        var count = 0
        repeat(3) { count++ }
        assertEquals(3, count)
    }

    @Test
    fun `L6 default and named arguments replace builder overloads`() {
        fun connect(
            host: String,
            port: Int = 35000,
            timeoutMs: Long = 5_000,
            secure: Boolean = true
        ) =
            "$host:$port timeout=$timeoutMs secure=$secure"

        assertEquals("obd:35000 timeout=5000 secure=true", connect("obd"))
        // Named arguments: skip what you don't need, order does not matter
        assertEquals("obd:35000 timeout=5000 secure=false", connect("obd", secure = false))
        assertEquals(
            "obd:1 timeout=10 secure=true",
            connect(timeoutMs = 10, port = 1, host = "obd")
        )


    }

    @Test
    fun `L7 == compares content, === compares references`() {
        val a = listOf(1, 2, 3)
        val b = listOf(1, 2, 3)

        assertTrue(a == b)       // structural equality -> calls equals()
        assertFalse(a === b)     // referential equality -> is it the SAME object in memory?
        assertNotSame(a, b)

        // In Kotlin you almost always want ==  (it is also null-safe: null == null is true)
    }

    @Test
    fun `L8 Unit, Any and Nothing`() {
        // Unit = "returns nothing useful" (like void). You rarely write it.
        fun log(message: String): Unit = println(message)
        log("Unit is Kotlin's void")

        // Any = parent of every non-null type (like Object in Java)
        val things: List<Any> = listOf(1, "two", 3.0)
        assertEquals(3, things.size)

        // Nothing = "this never returns" (it always throws). TODO() returns Nothing —
        // that is why exercises with TODO() compile even though they return e.g. String.
        fun fail(reason: String): Nothing = throw IllegalStateException(reason)
        val ok: String = if (things.isNotEmpty()) "fine" else fail("empty")
        assertEquals("fine", ok)
    }
}

/* ============================================================================
 *  PRACTICE — replace each TODO() so the tests in W01_Practice turn green
 * ============================================================================ */

// E1: Return "<brand> <model> (<year>)", e.g. "VW Golf (2019)". Use a string template.
fun formatVehicle(brand: String, model: String, year: Int): String {
    return "$brand $model ($year)"
}

// E2: Map a gear letter to its name using `when`:
//     'P' -> "Park", 'R' -> "Reverse", 'N' -> "Neutral", 'D' -> "Drive", anything else -> "Unknown"
fun gearName(gear: Char): String {
    return when (gear) {
        'P' -> "Park"
        'R' -> "Reverse"
        'N' -> "Neutral"
        'D' -> "Drive"
        else -> "Unknown"
    }
}

// E3: Battery status by voltage:
//     below 12.0 -> "Low", 12.0 up to and including 14.8 -> "OK", above 14.8 -> "Overcharge"
//     Tip: use `when` and ranges (12.0..14.8)
fun batteryStatus(voltage: Double): String {
    return when {
        voltage < 12.0  -> "Low"
        voltage in 12.0..14.8 -> "OK"
        else -> "Overcharge"
    }
}

// E4: Sum all even numbers from 0 to `upTo` (inclusive). Use a range with `step` or a loop.
fun sumOfEvenNumbers(upTo: Int): Int {
    val numbers = (0..upTo step 2).toList()
    println(numbers)
   return numbers.sum()

//    var sum = 0
//    for (n in 0..upTo step 2) sum += n
//    return sum
}

// Used by E5 — do not change this function
fun buildRequest(ecu: Int, service: Int = 0x22, timeoutMs: Long = 1_000, retries: Int = 3): String =
    "ecu=$ecu service=$service timeout=$timeoutMs retries=$retries"

class W01_Practice {

    @Test
    fun `E1 formatVehicle`() {
        assertEquals("VW Golf (2019)", formatVehicle("VW", "Golf", 2019))
        assertEquals("Audi A4 (2008)", formatVehicle("Audi", "A4", 2008))
    }

    @Test
    fun `E2 gearName`() {
        assertEquals("Park", gearName('P'))
        assertEquals("Reverse", gearName('R'))
        assertEquals("Neutral", gearName('N'))
        assertEquals("Drive", gearName('D'))
        assertEquals("Unknown", gearName('X'))
    }

    @Test
    fun `E3 batteryStatus`() {
        assertEquals("Low", batteryStatus(11.9))
        assertEquals("OK", batteryStatus(12.0))
        assertEquals("OK", batteryStatus(14.8))
        assertEquals("Overcharge", batteryStatus(15.1))
    }

    @Test
    fun `E4 sumOfEvenNumbers`() {
        assertEquals(0, sumOfEvenNumbers(0))
        assertEquals(6, sumOfEvenNumbers(4))   // 0 + 2 + 4
        assertEquals(30, sumOfEvenNumbers(11)) // 0 + 2 + 4 + 6 + 8 + 10
    }

    @Test
    fun `E5 call buildRequest with named arguments`() {
        // Call buildRequest with ecu = 0x01 and retries = 5, keep every other default.
        val result: String =buildRequest(  retries = 5, ecu = 0x01)

        assertEquals("ecu=1 service=34 timeout=1000 retries=5", result)
    }

    fun doSmth(long: Double, lat:Double) {

    }

    fun doSmthWrong(lat: Double, long:Double) {

    }

    fun test() {
        doSmth(long = 10.0, 15.0)
    }
}
