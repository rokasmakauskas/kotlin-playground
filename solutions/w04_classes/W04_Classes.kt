package w04_classes

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/*
 * ============================================================================
 *  WORKSHOP 04 — Classes, inheritance, interfaces
 * ============================================================================
 *  constructors & init · properties with getters/setters · visibility
 *  open / override / abstract · interfaces with default methods · composition
 *
 *  Kotlin classes are FINAL by default. You must write `open` to allow inheritance.
 * ============================================================================
 */

// ----- Learn: types used in the examples below ------------------------------

class Vehicle(val vin: String, val brand: String, mileage: Int = 0) {   // primary constructor
    init {
        require(vin.length == 17) { "VIN must have 17 characters" }     // runs on creation
    }

    var mileage: Int = mileage
        private set                                                     // readable outside, writable only inside

    val isNew: Boolean
        get() = mileage < 100                                           // computed every time it's read

    fun drive(km: Int) {
        mileage += km
    }
}

open class ControlUnit(val address: Int, val name: String) {            // open -> can be extended
    open fun describe(): String = "[$address] $name"
    fun ping(): String = "pong from $name"                              // final -> can't be overridden
}

class EngineUnit(private val rpm: Int) : ControlUnit(0x01, "Engine") {
    override fun describe(): String = super.describe() + " @ $rpm rpm"
}

abstract class Sensor(val name: String) {                               // can't create Sensor() directly
    abstract fun read(): Double                                         // every child MUST implement
    fun report(): String = "$name: ${read()}"
}

class OilPressureSensor : Sensor("Oil pressure") {
    override fun read() = 3.5
}

interface Connectable {
    val isConnected: Boolean
    fun connect()
    fun status(): String = if (isConnected) "online" else "offline"     // default implementation
}

interface Nameable {
    val displayName: String
}

class BluetoothAdapter(override val displayName: String) : Connectable, Nameable {  // many interfaces, one class
    override var isConnected = false
        private set

    override fun connect() {
        isConnected = true
    }
}

// Composition: a Car HAS an engine, instead of a Car IS an engine
class Engine { fun start() = "vroom" }
class ComposedCar(private val engine: Engine) {
    fun start() = "Car: ${engine.start()}"
}

class W04_Learn {

    @Test
    fun `L1 constructor, init block and validation`() {
        val golf = Vehicle("WVWZZZ1KZAW000001", "VW")
        assertEquals("VW", golf.brand)
        assertFailsWith<IllegalArgumentException> { Vehicle("TOO-SHORT", "VW") }
    }

    @Test
    fun `L2 properties with private setter and custom getter`() {
        val golf = Vehicle("WVWZZZ1KZAW000001", "VW")
        assertTrue(golf.isNew)

        // golf.mileage = 0          // <- compile error: setter is private
        golf.drive(250)
        assertEquals(250, golf.mileage)
        assertFalse(golf.isNew)      // getter recalculated
    }

    @Test
    fun `L3 inheritance with open and override`() {
        val units: List<ControlUnit> = listOf(ControlUnit(0x03, "ABS"), EngineUnit(rpm = 800))

        assertEquals(listOf("[3] ABS", "[1] Engine @ 800 rpm"), units.map { it.describe() })
        assertEquals("pong from Engine", units[1].ping())
    }

    @Test
    fun `L4 abstract classes`() {
        val sensor: Sensor = OilPressureSensor()
        assertEquals("Oil pressure: 3.5", sensor.report())
        // Sensor("x")                 // <- compile error: cannot create an abstract class
    }

    @Test
    fun `L5 interfaces and default methods`() {
        val adapter = BluetoothAdapter("OBDeleven")
        assertEquals("offline", adapter.status())
        adapter.connect()
        assertEquals("online", adapter.status())

        // The same object can be seen through different interfaces
        val asNameable: Nameable = adapter
        assertEquals("OBDeleven", asNameable.displayName)
    }

    @Test
    fun `L6 type checks with is and when`() {
        fun kind(thing: Any): String = when (thing) {
            is EngineUnit -> "engine unit"                // check the most specific type first
            is ControlUnit -> "unit ${thing.name}"        // smart cast: thing is ControlUnit here
            is Connectable -> "connectable"
            else -> "unknown"
        }
        assertEquals("engine unit", kind(EngineUnit(900)))
        assertEquals("unit ABS", kind(ControlUnit(3, "ABS")))
        assertEquals("connectable", kind(BluetoothAdapter("x")))
    }

    @Test
    fun `L7 prefer composition over inheritance`() {
        assertEquals("Car: vroom", ComposedCar(Engine()).start())
        // Easy to swap Engine for a fake in tests, no deep class trees.
    }
}

/* ============================================================================
 *  PRACTICE
 * ============================================================================ */

// E1: Odometer
//  - must reject a negative initial value (IllegalArgumentException) — tip: init + require
//  - drive(distance) adds km; reject distance <= 0 with IllegalArgumentException
//  - km is readable from outside but NOT settable from outside (already done for you)
//  - serviceDue is true when km is at or above nextServiceKm
//  - nextServiceKm: service every 15_000 km -> next multiple of 15_000 above km
//      0 -> 15_000, 14_999 -> 15_000, 15_000 -> 30_000
class Odometer(initialKm: Int) {
    var km: Int = initialKm
        private set

    init {
        require(initialKm >= 0) { "Initial km can't be negative" }
    }

    fun drive(distance: Int) {
        require(distance > 0) { "Distance must be positive" }
        km += distance
    }

    val nextServiceKm: Int
        get() {
            return (km / 15_000 + 1) * 15_000
        }
}

// E2: Implement the default method hasFaults() in the interface,
//     then complete GearboxUnit (it keeps its own list of faults).
interface DiagnosableUnit {
    val name: String
    fun faults(): List<String>
    fun clearFaults()
    fun hasFaults(): Boolean {
        return faults().isNotEmpty()
    }
}

class GearboxUnit(initialFaults: List<String>) : DiagnosableUnit {
    private val stored = initialFaults.toMutableList()

    override val name: String = "Gearbox"

    override fun faults(): List<String> {
        return stored.toList()
    }

    override fun clearFaults() {
        stored.clear()
    }
}

// E3: CoolantSensor extends Sensor (see Learn section).
//     The raw value from the car is "temperature + 40" (so raw 130 means 90°C).
//     - read() returns the real temperature as Double
//     - override describe(): "Coolant: 90.0°C"
abstract class TemperatureSensor(val name: String) {
    abstract fun read(): Double
    open fun describe(): String = "$name: ${read()}"
}

class CoolantSensor(private val raw: Int) : TemperatureSensor("Coolant") {
    override fun read(): Double {
        return (raw - 40).toDouble()
    }

    override fun describe(): String = "$name: ${read()}°C"
}

class W04_Practice {

    @Test
    fun `E1 odometer validation`() {
        assertFailsWith<IllegalArgumentException> { Odometer(-1) }
        val odo = Odometer(100)
        assertFailsWith<IllegalArgumentException> { odo.drive(0) }
        assertFailsWith<IllegalArgumentException> { odo.drive(-50) }
    }

    @Test
    fun `E1 odometer driving and service`() {
        val odo = Odometer(14_000)
        assertEquals(15_000, odo.nextServiceKm)
        odo.drive(999)
        assertEquals(14_999, odo.km)
        assertEquals(15_000, odo.nextServiceKm)
        odo.drive(1)
        assertEquals(30_000, odo.nextServiceKm)
        assertEquals(15_000, Odometer(0).nextServiceKm)
    }

    @Test
    fun `E2 gearbox unit`() {
        val gearbox: DiagnosableUnit = GearboxUnit(listOf("P0700", "P0730"))
        assertEquals("Gearbox", gearbox.name)
        assertTrue(gearbox.hasFaults())
        assertEquals(listOf("P0700", "P0730"), gearbox.faults())

        gearbox.clearFaults()
        assertFalse(gearbox.hasFaults())
        assertEquals(emptyList(), gearbox.faults())
    }

    @Test
    fun `E3 coolant sensor`() {
        val sensor: TemperatureSensor = CoolantSensor(raw = 130)
        assertEquals(90.0, sensor.read())
        assertEquals("Coolant: 90.0°C", sensor.describe())
        assertEquals(-40.0, CoolantSensor(0).read())
    }
}
