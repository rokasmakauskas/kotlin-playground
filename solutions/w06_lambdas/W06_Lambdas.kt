package w06_lambdas

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/*
 * ============================================================================
 *  WORKSHOP 06 — Lambdas, higher-order functions, extensions, scope functions
 * ============================================================================
 *  function types (Int) -> String · it · trailing lambdas · function references
 *  closures · extension functions/properties · let / apply / also / run / with
 *
 *  Scope functions cheat-sheet:
 *  ┌────────┬──────────────┬──────────────────┬──────────────────────────────────────┐
 *  │        │ object is    │ returns          │ typical use                          │
 *  ├────────┼──────────────┼──────────────────┼──────────────────────────────────────┤
 *  │ let    │ it           │ lambda result    │ x?.let { ... } null checks, mapping  │
 *  │ apply  │ this         │ the object       │ configure an object                  │
 *  │ also   │ it           │ the object       │ side effects (logging) in a chain    │
 *  │ run    │ this         │ lambda result    │ compute something from an object     │
 *  │ with   │ this         │ lambda result    │ with(obj) { many calls on obj }      │
 *  └────────┴──────────────┴──────────────────┴──────────────────────────────────────┘
 *  AI code often nests 3-4 of these. If you can't read it in one go, use plain code.
 * ============================================================================
 */

class RequestConfig {
    var host: String = ""
    var port: Int = 0
    var timeoutMs: Long = 0
    var headers: MutableMap<String, String> = mutableMapOf()
}

class W06_Learn {

    @Test
    fun `L1 lambdas are values with a function type`() {
        val double: (Int) -> Int = { x -> x * 2 }
        val triple: (Int) -> Int = { it * 3 }          // single parameter -> `it`
        val add: (Int, Int) -> Int = { a, b -> a + b }
        val greet: () -> String = { "Hello" }

        assertEquals(10, double(5))
        assertEquals(15, triple(5))
        assertEquals(7, add(3, 4))
        assertEquals("Hello", greet())
    }

    @Test
    fun `L2 higher-order functions take functions as parameters`() {
        fun measure(times: Int, read: (Int) -> Double): List<Double> =
            (1..times).map { attempt -> read(attempt) }

        // Trailing lambda: when the LAST parameter is a function, put it outside the ( )
        val values = measure(3) { attempt -> attempt * 1.5 }
        assertEquals(listOf(1.5, 3.0, 4.5), values)

        // That's why list.filter { } and list.map { } look the way they do
        val evens = listOf(1, 2, 3, 4).filter { it % 2 == 0 }
        assertEquals(listOf(2, 4), evens)
    }

    @Test
    fun `L3 function references with double colon`() {
        fun isValidCode(code: String) = code.length == 5

        val codes = listOf("P0300", "BAD", "U0100")
        assertEquals(listOf("P0300", "U0100"), codes.filter(::isValidCode))
        assertEquals(listOf("P0300", "BAD", "U0100"), codes.map(String::uppercase))
    }

    @Test
    fun `L4 functions can return functions, and lambdas capture variables`() {
        fun multiplier(factor: Int): (Int) -> Int = { it * factor }
        val toMillis = multiplier(1000)
        assertEquals(3000, toMillis(3))

        var clicks = 0
        val onClick = { clicks++ }                      // captures `clicks` (a closure)
        onClick(); onClick()
        assertEquals(2, clicks)
    }

    @Test
    fun `L5 extension functions and properties`() {
        // isDtc() and .km are declared just below this class — they look like members of String / Int!
        assertTrue("P0300".isDtc())
        assertFalse("hello".isDtc())
        assertEquals("150 km", 150.km)
        // Android KTX is mostly extension functions: context.getSystemService<...>() etc.
    }

    @Test
    fun `L6 scope functions`() {
        // apply: configure, returns the object itself
        val config = RequestConfig().apply {
            host = "obd.local"
            port = 35000
        }
        assertEquals("obd.local", config.host)

        // let: null-check + transform
        val maybePort: String? = "35000"
        val port: Int? = maybePort?.let { it.toIntOrNull() }
        assertEquals(35000, port)

        // also: side effect, returns the object
        val log = mutableListOf<String>()
        val codes = listOf("P0300").also { log += "loaded ${it.size} codes" }
        assertEquals(listOf("loaded 1 codes"), log)
        assertEquals(1, codes.size)

        // run: compute a value using the object as `this`
        val url = config.run { "tcp://$host:$port" }
        assertEquals("tcp://obd.local:35000", url)

        // with: same as run, but not an extension
        val summary = with(config) { "$host/$port" }
        assertEquals("obd.local/35000", summary)
    }

    @Test
    fun `L7 optional callbacks`() {
        fun connect(onSuccess: (String) -> Unit, onError: ((Throwable) -> Unit)? = null) {
            onSuccess("connected")
            onError?.invoke(IllegalStateException("never called here"))   // safe call on a nullable function
        }

        var result = ""
        connect(onSuccess = { result = it })
        assertEquals("connected", result)
    }

    @Test
    fun `L8 return inside lambdas - use labels`() {
        val seen = mutableListOf<Int>()
        listOf(1, 2, 3, 4).forEach {
            if (it == 2) return@forEach       // skips THIS item only (like `continue`)
            seen += it
        }
        assertEquals(listOf(1, 3, 4), seen)
        // A bare `return` inside forEach would return from the whole test function!
    }
}

// Extensions: add functions to existing classes without changing them (used in L5)
fun String.isDtc(): Boolean = matches(Regex("[PCBU][0-9A-F]{4}"))
val Int.km: String get() = "$this km"

/* ============================================================================
 *  PRACTICE
 * ============================================================================ */

// E1: Apply f to value two times. applyTwice(3) { it + 10 } == 23
fun applyTwice(value: Int, f: (Int) -> Int): Int {
    return f(f(value))
}

// E2: Extension function: format an Int as a hex byte: 10 -> "0x0A", 255 -> "0xFF"
//     Tip: "%02X".format(this)
fun Int.toHexByte(): String {
    return "0x%02X".format(this)
}

// E3: Extension property: true when the string looks like a fault code:
//     one of P, C, B, U followed by exactly 4 hex digits (0-9, A-F). "P0300" true, "X0300" false
val String.isValidDtc: Boolean
    get() {
        return matches(Regex("[PCBU][0-9A-F]{4}"))
    }

// E4: Run `block` up to `times` times. Stop as soon as it returns true.
//     Return true if any attempt succeeded.
fun retry(times: Int, block: (attempt: Int) -> Boolean): Boolean {
    for (attempt in 1..times) {
        if (block(attempt)) return true
    }
    return false
}

// E5: Create a RequestConfig with host "obd.local", port 35000, timeoutMs 2000
//     and header "Accept" -> "application/json". Use `apply`.
fun defaultConfig(): RequestConfig {
    return RequestConfig().apply {
        host = "obd.local"
        port = 35000
        timeoutMs = 2000
        headers["Accept"] = "application/json"
    }
}

// E6: Return a function that returns 1, 2, 3, ... each time it's called. Each counter is independent.
fun makeCounter(): () -> Int {
    var count = 0
    return { ++count }
}

// E7: Find the first fault that matches the predicate and transform it, or return null.
//     Generic! Works with any type. Tip: firstOrNull + let
fun <T, R> findAndMap(items: List<T>, predicate: (T) -> Boolean, transform: (T) -> R): R? {
    return items.firstOrNull(predicate)?.let(transform)
}

class W06_Practice {

    @Test
    fun `E1 applyTwice`() {
        assertEquals(23, applyTwice(3) { it + 10 })
        assertEquals(16, applyTwice(4) { it * 2 })
    }

    @Test
    fun `E2 toHexByte`() {
        assertEquals("0x0A", 10.toHexByte())
        assertEquals("0xFF", 255.toHexByte())
        assertEquals("0x01", 1.toHexByte())
    }

    @Test
    fun `E3 isValidDtc`() {
        assertTrue("P0300".isValidDtc)
        assertTrue("U0A1F".isValidDtc)
        assertFalse("X0300".isValidDtc)
        assertFalse("P030".isValidDtc)
        assertFalse("P03000".isValidDtc)
    }

    @Test
    fun `E4 retry`() {
        val attempts = mutableListOf<Int>()
        assertTrue(retry(5) { attempts += it; it == 3 })
        assertEquals(listOf(1, 2, 3), attempts, "should stop after success")

        var count = 0
        assertFalse(retry(4) { count++; false })
        assertEquals(4, count)
    }

    @Test
    fun `E5 defaultConfig`() {
        val config = defaultConfig()
        assertEquals("obd.local", config.host)
        assertEquals(35000, config.port)
        assertEquals(2000, config.timeoutMs)
        assertEquals(mapOf("Accept" to "application/json"), config.headers)
    }

    @Test
    fun `E6 makeCounter`() {
        val a = makeCounter()
        val b = makeCounter()
        assertEquals(1, a())
        assertEquals(2, a())
        assertEquals(1, b())
        assertEquals(3, a())
    }

    @Test
    fun `E7 findAndMap`() {
        val codes = listOf("B1000", "P0300", "P0171")
        assertEquals("p0300", findAndMap(codes, { it.startsWith("P") }, { it.lowercase() }))
        assertNull(findAndMap(codes, { it.startsWith("U") }, { it.length }))
        assertEquals(4, findAndMap(listOf(1, 2, 3), { it > 1 }, { it * 2 }))
    }
}
