package w10_generics_delegation

import org.junit.jupiter.api.Test
import kotlin.properties.Delegates
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNull

/*
 * ============================================================================
 *  WORKSHOP 10 — Generics and delegation (optional / advanced)
 * ============================================================================
 *  generic classes & functions · constraints · out / in · reified
 *  property delegates (lazy, observable, map) · interface delegation with `by`
 * ============================================================================
 */

class Box<T>(val content: T)

fun <T> firstOrDefault(items: List<T>, default: T): T = items.firstOrNull() ?: default

fun <T : Comparable<T>> largest(a: T, b: T): T = if (a > b) a else b     // T must be comparable

// `out T` = this type only PRODUCES T. That's why Outcome<Nothing> fits into Outcome<String>.
sealed interface Outcome<out T> {
    data class Ok<T>(val value: T) : Outcome<T>
    data class Err(val message: String) : Outcome<Nothing>
}

inline fun <reified T> List<Any>.onlyOfType(): List<T> = filter { it is T }.map { it as T }

interface VehicleRepository {
    fun getVehicle(vin: String): String?
    fun allVehicles(): List<String>
}

class InMemoryVehicleRepository : VehicleRepository {
    private val data = mapOf("VIN1" to "Golf", "VIN2" to "Passat")
    override fun getVehicle(vin: String) = data[vin]
    override fun allVehicles() = data.values.toList()
}

class W10_Learn {

    @Test
    fun `L1 generic classes and functions`() {
        val intBox = Box(42)                       // Box<Int>, inferred
        val textBox: Box<String> = Box("Golf")
        assertEquals(42, intBox.content)
        assertEquals("Golf", textBox.content)

        assertEquals("none", firstOrDefault(emptyList(), "none"))
        assertEquals(7, largest(3, 7))
        assertEquals("b", largest("a", "b"))
    }

    @Test
    fun `L2 a typed result with out and Nothing`() {
        fun loadName(ok: Boolean): Outcome<String> =
            if (ok) Outcome.Ok("Golf") else Outcome.Err("Not found")   // Err is Outcome<Nothing>, still fits

        val result = loadName(ok = false)
        val text = when (result) {
            is Outcome.Ok -> result.value
            is Outcome.Err -> "Error: ${result.message}"
        }
        assertEquals("Error: Not found", text)
        // Kotlin's own Result<T> works the same way. Many apps use a sealed type like this.
    }

    @Test
    fun `L3 reified type parameters keep the type at runtime`() {
        val mixed: List<Any> = listOf(1, "P0300", 2.5, "U0100")
        assertEquals(listOf("P0300", "U0100"), mixed.onlyOfType<String>())
        assertEquals(listOf(1), mixed.onlyOfType<Int>())
        // Without `inline` + `reified`, `it is T` does not compile (type erasure).
    }

    @Test
    fun `L4 property delegates`() {
        class Ecu {
            val history = mutableListOf<Double>()
            var voltage: Double by Delegates.observable(12.0) { _, _, new -> history += new }
        }
        val ecu = Ecu()
        ecu.voltage = 12.6
        ecu.voltage = 13.9
        assertEquals(listOf(12.6, 13.9), ecu.history)

        class Config(map: Map<String, Any?>) {
            val host: String by map                 // read properties from a map
            val port: Int by map
        }
        val config = Config(mapOf("host" to "obd.local", "port" to 35000))
        assertEquals("obd.local", config.host)
        assertEquals(35000, config.port)
    }

    @Test
    fun `L5 interface delegation with by`() {
        // Implement the interface by forwarding everything to `inner`, override only what you need
        class LoggingRepository(private val inner: VehicleRepository) : VehicleRepository by inner {
            val log = mutableListOf<String>()
            override fun getVehicle(vin: String): String? {
                log += "get $vin"
                return inner.getVehicle(vin)
            }
        }

        val repo = LoggingRepository(InMemoryVehicleRepository())
        assertEquals("Golf", repo.getVehicle("VIN1"))
        assertEquals(listOf("Golf", "Passat"), repo.allVehicles())   // forwarded automatically
        assertEquals(listOf("get VIN1"), repo.log)
    }
}

/* ============================================================================
 *  PRACTICE
 * ============================================================================ */

// E1: Generic extension: return the second element or null.
fun <T> List<T>.secondOrNull(): T? {
    return if (size >= 2) this[1] else null
}

// E2: A generic cache. get(key) calls loader only the first time for each key.
//     Tip: a private MutableMap and getOrPut
class Cache<K, V>(private val loader: (K) -> V) {
    private val values = mutableMapOf<K, V>()

    fun get(key: K): V {
        return values.getOrPut(key) { loader(key) }
    }
}

// E3: map for Outcome: transform the value of Ok, keep Err as it is.
fun <T, R> Outcome<T>.map(transform: (T) -> R): Outcome<R> {
    return when (this) {
        is Outcome.Ok -> Outcome.Ok(transform(value))
        is Outcome.Err -> this
    }
}

// E4: Count how many items are of type T. Needs inline + reified.
inline fun <reified T> countOfType(items: List<Any>): Int {
    return items.count { it is T }
}

// E5: CountingRepository counts getVehicle() calls and forwards everything to `inner`.
//     Use interface delegation (`by inner`) so you only write getVehicle yourself.
class CountingRepository(private val inner: VehicleRepository) : VehicleRepository by inner {
    var getCalls = 0
        private set

    override fun getVehicle(vin: String): String? {
        getCalls++
        return inner.getVehicle(vin)
    }
}

class W10_Practice {

    @Test
    fun `E1 secondOrNull`() {
        assertEquals("b", listOf("a", "b", "c").secondOrNull())
        assertNull(listOf(1).secondOrNull())
        assertNull(emptyList<Int>().secondOrNull())
    }

    @Test
    fun `E2 Cache`() {
        var loads = 0
        val cache = Cache<String, Int> { key -> loads++; key.length }
        assertEquals(5, cache.get("P0300"))
        assertEquals(5, cache.get("P0300"))
        assertEquals(3, cache.get("ABS"))
        assertEquals(2, loads)
    }

    @Test
    fun `E3 Outcome map`() {
        val ok: Outcome<String> = Outcome.Ok("golf")
        val err: Outcome<String> = Outcome.Err("offline")
        assertEquals(Outcome.Ok(4), ok.map { it.length })
        assertEquals(Outcome.Err("offline"), err.map { it.length })
    }

    @Test
    fun `E4 countOfType`() {
        val mixed: List<Any> = listOf(1, "a", 2, 3.0, "b", 4)
        assertEquals(3, countOfType<Int>(mixed))
        assertEquals(2, countOfType<String>(mixed))
    }

    @Test
    fun `E5 CountingRepository`() {
        val repo = CountingRepository(InMemoryVehicleRepository())
        assertEquals("Golf", repo.getVehicle("VIN1"))
        assertNull(repo.getVehicle("NOPE"))
        assertEquals(2, repo.getCalls)
        assertEquals(listOf("Golf", "Passat"), repo.allVehicles())
        assertIs<VehicleRepository>(repo)
    }
}
