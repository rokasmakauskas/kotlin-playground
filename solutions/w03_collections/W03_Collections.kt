package w03_collections

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

/*
 * ============================================================================
 *  WORKSHOP 03 — Collections
 * ============================================================================
 *  List vs Set vs Map · read-only vs mutable · map / filter / find / groupBy ...
 *  List lookup vs Map lookup · Sequences
 *
 *  List -> ordered, duplicates allowed        ["P0300", "P0300", "U0100"]
 *  Set  -> unique items                       {"P0300", "U0100"}
 *  Map  -> key -> value lookup                {"P0300" -> "Misfire", ...}
 * ============================================================================
 */

enum class Severity { LOW, MEDIUM, HIGH }

data class FaultCode(val code: String, val ecu: String, val severity: Severity)

val sampleFaults = listOf(
    FaultCode("P0300", "Engine", Severity.HIGH),
    FaultCode("P0171", "Engine", Severity.MEDIUM),
    FaultCode("C0035", "ABS", Severity.HIGH),
    FaultCode("B1000", "Airbag", Severity.LOW),
    FaultCode("U0100", "ABS", Severity.MEDIUM),
)

class W03_Learn {

    @Test
    fun `L1 list, set and map`() {
        val list = listOf("P0300", "P0300", "U0100")
        val set = setOf("P0300", "P0300", "U0100")
        val map = mapOf("P0300" to "Misfire", "U0100" to "Lost communication")

        assertEquals(3, list.size)
        assertEquals(2, set.size)                     // duplicates removed
        assertEquals("Misfire", map["P0300"])          // lookup by key
        assertEquals("P0300", list[0])                 // lookup by index
    }

    @Test
    fun `L2 read-only vs mutable collections`() {
        val readOnly: List<String> = listOf("ABS")
        // readOnly.add("ESP")                         // <- compile error: List has no add()

        val mutable: MutableList<String> = mutableListOf("ABS")
        mutable.add("ESP")
        mutable += "Airbag"
        assertEquals(listOf("ABS", "ESP", "Airbag"), mutable)

        // GOTCHA: read-only does NOT mean immutable. It's just a read-only VIEW.
        val view: List<String> = mutable
        mutable.add("Engine")
        assertEquals(4, view.size)                     // the "read-only" list changed!
    }

    @Test
    fun `L3 val list vs var list are different things`() {
        val canAdd = mutableListOf(1)                  // reference fixed, content changes
        canAdd.add(2)

        var canReassign = listOf(1)                    // content fixed, reference changes
        canReassign = canReassign + 2                  // creates a NEW list

        assertEquals(canAdd, canReassign)
    }

    @Test
    fun `L4 working with maps`() {
        val names = mapOf(0x01 to "Engine", 0x03 to "ABS")

        assertNull(names[0x15])                        // missing key -> null
        assertEquals("Unknown", names[0x15] ?: "Unknown")
        assertEquals("Unknown", names.getOrElse(0x15) { "Unknown" })
        assertFailsWith<NoSuchElementException> { names.getValue(0x15) }

        val bigger = names + (0x15 to "Airbag")         // returns a NEW map
        assertEquals(2, names.size)
        assertEquals(3, bigger.size)

        val lines = mutableListOf<String>()
        for ((address, name) in names) lines += "$address=$name"
        assertEquals(listOf("1=Engine", "3=ABS"), lines)
    }

    @Test
    fun `L5 transforming - map, filter, find, any, all, count, sumOf`() {
        val codes = sampleFaults.map { it.code }
        assertEquals(listOf("P0300", "P0171", "C0035", "B1000", "U0100"), codes)

        val absFaults = sampleFaults.filter { it.ecu == "ABS" }
        assertEquals(2, absFaults.size)

        assertEquals("C0035", sampleFaults.find { it.code.startsWith("C") }?.code)
        assertNull(sampleFaults.firstOrNull { it.ecu == "Radio" })
        // first { } THROWS when nothing matches — prefer firstOrNull / find
        assertFailsWith<NoSuchElementException> { sampleFaults.first { it.ecu == "Radio" } }

        assertTrue(sampleFaults.any { it.severity == Severity.HIGH })
        assertFalse(sampleFaults.all { it.severity == Severity.HIGH })
        assertEquals(2, sampleFaults.count { it.severity == Severity.HIGH })
        assertEquals(25, sampleFaults.sumOf { it.code.length })
    }

    @Test
    fun `L6 grouping, indexing, sorting`() {
        val byEcu: Map<String, List<FaultCode>> = sampleFaults.groupBy { it.ecu }
        assertEquals(2, byEcu.getValue("Engine").size)

        val byCode: Map<String, FaultCode> = sampleFaults.associateBy { it.code }
        assertEquals("Airbag", byCode.getValue("B1000").ecu)

        val (high, other) = sampleFaults.partition { it.severity == Severity.HIGH }
        assertEquals(2, high.size)
        assertEquals(3, other.size)

        assertEquals("B1000", sampleFaults.sortedBy { it.code }.first().code)
        assertEquals(listOf("ABS", "Airbag", "Engine"), sampleFaults.map { it.ecu }.distinct().sorted())
    }

    @Test
    fun `L7 list lookup vs map lookup`() {
        val faults = (1..10_000).map { FaultCode("P$it", "Engine", Severity.LOW) }

        // List: walks the list item by item -> slow for big lists if done often (O(n))
        val viaList = faults.find { it.code == "P9999" }

        // Map: jumps straight to the item (O(1)). Build it once, look up many times.
        val index = faults.associateBy { it.code }
        val viaMap = index["P9999"]

        assertEquals(viaList, viaMap)
    }

    @Test
    fun `L8 sequences are lazy`() {
        var listSteps = 0
        sampleFaults.map { listSteps++; it.code }.first()
        assertEquals(5, listSteps)          // the whole list was mapped

        var sequenceSteps = 0
        sampleFaults.asSequence().map { sequenceSteps++; it.code }.first()
        assertEquals(1, sequenceSteps)      // only what was needed

        // Use sequences for long chains on big collections. For small lists, plain lists are fine.
    }
}

/* ============================================================================
 *  PRACTICE — use sampleFaults (top of file) to reason about expected results
 * ============================================================================ */

// E1: Return codes of HIGH severity faults, sorted alphabetically.
fun highSeverityCodes(faults: List<FaultCode>): List<String> {
    return faults.filter { it.severity == Severity.HIGH }.map { it.code }.sorted()
}

// E2: Group faults by ECU name.
fun faultsByEcu(faults: List<FaultCode>): Map<String, List<FaultCode>> {
    return faults.groupBy { it.ecu }
}

// E3: Count how many faults there are per severity.
fun countBySeverity(faults: List<FaultCode>): Map<Severity, Int> {
    return faults.groupingBy { it.severity }.eachCount()
}

// E4: Find a fault by code, or null if there is none.
fun findByCode(faults: List<FaultCode>, code: String): FaultCode? {
    return faults.find { it.code == code }
}

// E5: Return a map: ECU name -> list of its codes, but only for ECUs that have a HIGH fault.
fun ecusWithHighFaults(faults: List<FaultCode>): Map<String, List<String>> {
    return faults
        .groupBy { it.ecu }
        .filterValues { list -> list.any { it.severity == Severity.HIGH } }
        .mapValues { (_, list) -> list.map { it.code } }
}

// E6: Nobody outside Garage should be able to change its vehicle list.
//     - add() ignores blank names and duplicates
//     - `vehicles` must give callers a list they can't use to modify the garage
//     Tip: keep a private MutableList and expose a read-only copy.
class Garage {
    private val _vehicles = mutableListOf<String>()
    val vehicles: List<String> get() = _vehicles.toList()

    fun add(name: String) {
        if (name.isBlank() || name in _vehicles) return
        _vehicles.add(name)
    }
}

class W03_Practice {

    @Test
    fun `E1 highSeverityCodes`() {
        assertEquals(listOf("C0035", "P0300"), highSeverityCodes(sampleFaults))
        assertEquals(emptyList(), highSeverityCodes(emptyList()))
    }

    @Test
    fun `E2 faultsByEcu`() {
        val result = faultsByEcu(sampleFaults)
        assertEquals(setOf("Engine", "ABS", "Airbag"), result.keys)
        assertEquals(listOf("C0035", "U0100"), result.getValue("ABS").map { it.code })
    }

    @Test
    fun `E3 countBySeverity`() {
        assertEquals(
            mapOf(Severity.HIGH to 2, Severity.MEDIUM to 2, Severity.LOW to 1),
            countBySeverity(sampleFaults),
        )
    }

    @Test
    fun `E4 findByCode`() {
        assertEquals("Airbag", findByCode(sampleFaults, "B1000")?.ecu)
        assertNull(findByCode(sampleFaults, "X9999"))
    }

    @Test
    fun `E5 ecusWithHighFaults`() {
        assertEquals(
            mapOf("Engine" to listOf("P0300", "P0171"), "ABS" to listOf("C0035", "U0100")),
            ecusWithHighFaults(sampleFaults),
        )
    }

    @Test
    fun `E6 garage protects its list`() {
        val garage = Garage()
        garage.add("Golf")
        garage.add("Golf")
        garage.add("  ")
        garage.add("Passat")
        assertEquals(listOf("Golf", "Passat"), garage.vehicles)

        // A sneaky caller casts the list back to MutableList and modifies it...
        @Suppress("UNCHECKED_CAST")
        (garage.vehicles as MutableList<String>).add("Stolen car")
        assertEquals(listOf("Golf", "Passat"), garage.vehicles, "the garage must not be affected")
    }
}
