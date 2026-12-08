package w00_programming_basics

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotSame
import kotlin.test.assertSame
import kotlin.test.assertTrue

/*
 * ============================================================================
 *  WORKSHOP 00 — Programming basics (start here, before W01)
 * ============================================================================
 *  how code runs · bits, bytes & hex · number types and their memory size
 *  beginner surprises · boxing & generic types · functions · classes & objects
 *  public / private / protected / internal · object & companion · interfaces
 *
 *  Companion doc: "Kotlin Learning Path — W00: Programming Basics"
 *
 *  W00_Learn    -> green tests. Read them, change values, break them on purpose.
 *  W00_Practice -> red until you replace every TODO() with real code.
 *
 *  Run: click the green ▶ next to a class or a single test.
 *
 *  New to tests? assertEquals(expected, actual) checks that two values are equal.
 *  If they aren't, the test turns red and shows what it got instead.
 * ============================================================================
 */

// ---- Used by the Learn tests ------------------------------------------------------------

class Car(val vin: String, val brand: String, var mileageKm: Int) {   // (...) = constructor
    fun drive(km: Int) {                                               // method = function inside a class
        mileageKm += km
    }

    fun describe() = "$brand, $mileageKm km"
}

open class BluetoothAdapter {                          // open = other classes may extend it
    private var socketOpen = false                     // private   -> only this class
    protected val retries = 3                          // protected -> this class + subclasses
    internal fun debugInfo() = "open=$socketOpen"      // internal  -> anywhere in this module (this project)

    fun connect() {                                    // public (the default) -> everyone
        socketOpen = true
    }

    fun isOpen() = socketOpen
}

class TestBluetoothAdapter : BluetoothAdapter() {
    fun retryText() = "Will retry $retries times"      // OK: subclasses can see protected
    // fun peek() = socketOpen                         // <- uncomment: compile error, socketOpen is private
}

object AppSettings {                                   // object = exactly one instance, created on first use
    const val SUPPORT_EMAIL = "support@example.com"    // const = fixed when compiling
    var darkMode = false
}

class FaultCode private constructor(val code: String) {   // nobody outside can call the constructor...
    companion object {                                     // ...so they use this "static" factory instead
        fun parse(raw: String) = FaultCode(raw.trim().uppercase())
    }
}

interface Connectable {                                // interface = a promise: "I can do these things"
    fun connect(): Boolean
    fun disconnect()
}

class UsbAdapter : Connectable {
    var isConnected = false
        private set                                    // readable by everyone, changeable only in here

    override fun connect(): Boolean {                  // override = "this is my version"
        isConnected = true
        return true
    }

    override fun disconnect() {
        isConnected = false
    }
}

abstract class ControlUnit(val address: Int) {         // abstract = a template, can't be created directly
    abstract val name: String                          // every child must fill this in
    fun describe() = "$name at address ${address.toString(16).padStart(2, '0')}"
}

class EngineControlUnit : ControlUnit(0x01) {
    override val name = "Engine"
}

class AbsControlUnit : ControlUnit(0x03) {
    override val name = "ABS brakes"
}

class Box<T>(val value: T)                             // generic: T = "some type, chosen by the user"

class W00_Learn {

    @Test
    fun `L1 code is checked first, then run`() {
        // 1. The COMPILER checks your code. Mistakes here = compile errors (red underline). Nothing runs.
        // 2. The program RUNS on the JVM (on a phone: ART). Mistakes here = runtime errors (exceptions).
        val vin = "WVWZZZ1KZAW000001"      // val = read-only
        var mileageKm = 120_000             // var = can change
        mileageKm += 500

        // vin = "something else"          // <- uncomment: compile error "Val cannot be reassigned"
        // val doors: Int = "five"         // <- uncomment: compile error, a String is not an Int

        assertEquals(17, vin.length)
        assertEquals(120_500, mileageKm)

        // This compiles fine but fails while RUNNING: "ten" isn't a number.
        // The { } block is code we expect to crash.
        assertFailsWith<NumberFormatException> { "ten".toInt() }
    }

    @Test
    fun `L2 bits, bytes, hex and the size of each number type`() {
        // 1 bit = 0 or 1.   1 byte = 8 bits = 256 possible values.
        // Hex = base 16, written with 0x. Two hex digits = one byte. Cars talk in bytes!
        assertEquals(26, 0x1A)
        assertEquals(255, 0xFF)
        assertEquals(248, "F8".toInt(16))           // hex text -> number
        assertEquals("f8", 248.toString(16))        // number -> hex text

        // Engine RPM reply "41 0C 1A F8": A = 0x1A, B = 0xF8, RPM = (A * 256 + B) / 4
        assertEquals(1726, (0x1A * 256 + 0xF8) / 4)

        // Memory per value:
        assertEquals(1, Byte.SIZE_BYTES)      // -128 .. 127
        assertEquals(2, Short.SIZE_BYTES)     // -32_768 .. 32_767
        assertEquals(4, Int.SIZE_BYTES)       // about ±2.1 billion       <- default for whole numbers
        assertEquals(8, Long.SIZE_BYTES)      // about ±9.2 × 10^18       <- timestamps in milliseconds
        assertEquals(4, Float.SIZE_BYTES)     // 6-7 significant digits
        assertEquals(8, Double.SIZE_BYTES)    // 15-16 significant digits <- default for decimals
        assertEquals(2, Char.SIZE_BYTES)      // one character, 'A'
        // Boolean: true/false, about 1 byte (the JVM decides).
        // String: an object, roughly 40 bytes + 1-2 bytes per character.

        assertEquals(127, Byte.MAX_VALUE.toInt())
        assertEquals(2_147_483_647, Int.MAX_VALUE)

        // Unsigned types: same size, no negative numbers, so they reach twice as high
        assertEquals(255, UByte.MAX_VALUE.toInt())
        val rawByte: UByte = 0xF8u
        assertEquals(248, rawByte.toInt())

        // Kotlin picks the type from the value
        assertIs<Int>(42)
        assertIs<Long>(3_000_000_000)          // too big for an Int -> Long
        assertIs<Double>(12.6)
        assertIs<Float>(0.5f)
    }

    @Test
    fun `L3 four surprises that catch every beginner`() {
        // 1. Whole-number division drops the remainder
        assertEquals(3, 7 / 2)
        assertEquals(3.5, 7 / 2.0)

        // 2. Overflow wraps around silently, no error
        val max = Int.MAX_VALUE
        assertEquals(Int.MIN_VALUE, max + 1)

        // 3. Decimals aren't exact -> never store money in a Double
        assertEquals("0.30000000000000004", (0.1 + 0.2).toString())

        // 4. No automatic conversion between number types
        val small: Int = 5
        // val direct: Long = small          // <- uncomment: compile error, an Int is not a Long
        val wide: Long = small.toLong()
        assertEquals(5L, wide)
        assertEquals(-126, 130.toByte().toInt())    // narrowing changes the value: 130 doesn't fit in a Byte
        assertEquals(-8, 0xF8.toByte().toInt())     // Byte is signed...
        assertEquals(248, 0xF8.toUByte().toInt())   // ...UByte is not
    }

    @Test
    fun `L4 nullable and generic types hold objects, not raw numbers`() {
        // Int        -> 4 raw bytes
        // Int?       -> may be null, so it's wrapped ("boxed") in an object: ~16 bytes + a reference to it
        // List<Int>  -> a GENERIC type: a List of Ints. It holds boxed Ints. IntArray holds raw Ints.
        // 1 million numbers: IntArray ≈ 4 MB, List<Int> ≈ 20 MB (approximate, typical 64-bit JVM)
        val raw = IntArray(3) { it * 10 }
        val boxed: List<Int> = raw.toList()
        assertEquals(listOf(0, 10, 20), boxed)

        // Generics: the type in < > is checked by the compiler
        val codes: MutableList<String> = mutableListOf("P0300")
        codes.add("P0171")
        // codes.add(42)                         // <- uncomment: compile error, 42 is not a String
        assertEquals(2, codes.size)

        val a = Box(42)                          // Box<Int>
        val b = Box("text")                      // Box<String>
        assertEquals(42, a.value)
        assertEquals("text", b.value)

        // null = "no value". Only types ending in ? may hold it.
        var nickname: String? = null
        assertEquals(0, nickname?.length ?: 0)   // ?. = only if not null, ?: = fallback (more in W02)
        nickname = "Blue"
        assertEquals(4, nickname.length)
    }

    @Test
    fun `L5 functions take inputs and give back a result`() {
        // Functions usually live at the top level of a file; here they sit inside the test to keep things together.
        //   name      parameters              return type
        fun addKm(current: Int, trip: Int): Int {
            return current + trip
        }

        fun addKmShort(current: Int, trip: Int) = current + trip                   // one expression: no braces, no return
        fun greet(name: String, greeting: String = "Hello") = "$greeting, $name!"  // default argument

        assertEquals(120_530, addKm(120_500, 30))
        assertEquals(105, addKmShort(100, 5))
        assertEquals("Hello, Ana!", greet("Ana"))
        assertEquals("Labas, Ana!", greet(name = "Ana", greeting = "Labas"))       // named arguments

        // A function that gives back nothing useful returns Unit. You don't have to write it.
        fun log(message: String) = println("[LOG] $message")
        log("Scan started")
    }

    @Test
    fun `L6 a class is a blueprint, an object is one thing built from it`() {
        val myCar = Car("WVWZZZ1KZAW000001", "Volkswagen", 120_500)   // create an instance
        myCar.drive(30)                                                // call a method
        assertEquals("Volkswagen, 120530 km", myCar.describe())

        // Variables hold REFERENCES (where the object lives in memory), not copies
        val sameCar = myCar
        sameCar.drive(100)
        assertEquals(120_630, myCar.mileageKm)       // changed through the other name!
        assertSame(myCar, sameCar)

        val otherCar = Car("TMBZZZ1Z0B0000001", "Skoda", 0)
        assertNotSame(myCar, otherCar)               // a second, separate object
        assertEquals(0, otherCar.mileageKm)
    }

    @Test
    fun `L7 visibility decides who can see what`() {
        val adapter = BluetoothAdapter()
        adapter.connect()                                   // public: anyone
        assertTrue(adapter.isOpen())
        assertEquals("open=true", adapter.debugInfo())      // internal: anyone in this module

        // adapter.socketOpen = false                       // <- uncomment: compile error, private
        // adapter.retries                                  // <- uncomment: compile error, protected

        assertEquals("Will retry 3 times", TestBluetoothAdapter().retryText())   // subclass sees protected

        // Rule: start with private and open up only what others really need ("encapsulation").
    }

    @Test
    fun `L8 object is a singleton, companion belongs to the class`() {
        val a = AppSettings
        val b = AppSettings
        assertSame(a, b)                     // two names, one single object

        a.darkMode = true
        assertTrue(b.darkMode)               // changed for EVERYONE: global state, use with care
        AppSettings.darkMode = false         // clean up so other tests aren't affected

        assertEquals("support@example.com", AppSettings.SUPPORT_EMAIL)

        val code = FaultCode.parse("  p0300 ")   // called on the class itself, not on an instance
        assertEquals("P0300", code.code)
        // FaultCode("P0300")                     // <- uncomment: compile error, the constructor is private
    }

    @Test
    fun `L9 interfaces promise abilities, abstract classes share code`() {
        val usb = UsbAdapter()
        val device: Connectable = usb            // code that needs "something that can connect" takes any Connectable
        assertTrue(device.connect())
        assertTrue(usb.isConnected)
        device.disconnect()
        assertFalse(usb.isConnected)

        // Polymorphism: all are ControlUnits, but each answers with its own name
        val units: List<ControlUnit> = listOf(EngineControlUnit(), AbsControlUnit())
        val lines = mutableListOf<String>()
        for (unit in units) {
            lines += unit.describe()
        }
        assertEquals(listOf("Engine at address 01", "ABS brakes at address 03"), lines)

        // ControlUnit(0x05)                     // <- uncomment: compile error, abstract classes can't be created
        // Interface vs abstract class: an interface holds no state and a class can implement many;
        // an abstract class can hold state and have a constructor, but a class extends only one.
    }
}

/* ============================================================================
 *  PRACTICE — replace each TODO() so the tests in W00_Practice turn green
 * ============================================================================ */

// E1: Replace every `Any` with the best type (Int, Long, Double, Boolean, String, Byte or UByte)
//     and every TODO() with a realistic value. Example: val speedKmh: Int = 90
object VehicleSnapshot {
    val faultCount: Int = 3
    val batteryVoltage: Double = 12.6
    val vin: String = "WVWZZZ1KZAW000001"
    val ignitionOn: Boolean = true
    val timestampMs: Long = 1_764_000_000_000
    val rawByte: UByte = 0xF8u          // Byte works too, but 0xF8 then needs .toByte() and reads as -8
}

// E2: Predict first, then check. Type the VALUE you expect (3), not the expression (7 / 2).
object Predictions {
    val sevenDividedByTwo: Int = 3                            // the .5 is dropped
    val sevenDividedByTwoPointZero: Double = 3.5              // one Double -> decimal division
    val maxIntPlusOne: Int = -2147483648                      // wraps around to Int.MIN_VALUE
    val pointOnePlusPointTwo: String = "0.30000000000000004"  // decimals aren't exact
}

// E3: Convert Celsius to Fahrenheit: F = C × 1.8 + 32.  Example: 90.0 -> 194.0
fun celsiusToFahrenheit(c: Double): Double {
    return c * 1.8 + 32
}

// E4: OBD-II replies arrive as hex text. The bytes after "41 xx" are A, B, ...
//     Coolant (PID 05), e.g. "41 05 7B":    temperature °C = A - 40          -> 83
//     Engine RPM (PID 0C), e.g. "41 0C 1A F8": RPM = (A * 256 + B) / 4       -> 1726
//     Tips: response.split(" ") -> ["41", "05", "7B"];  "7B".toInt(16) -> 123
fun coolantTempC(response: String): Int {
    val parts = response.split(" ")
    val a = parts[2].toInt(16)
    return a - 40
}

fun engineRpm(response: String): Int {
    val parts = response.split(" ")
    val a = parts[2].toInt(16)
    val b = parts[3].toInt(16)
    return (a * 256 + b) / 4
}

// E5: Right now anyone can change `trips` from outside, even to -5.
//     1. Make `trips` private.   2. Implement addTrip() and total().
//     3. In the test, uncomment the line marked <- uncomment, read the compile error, comment it out again.
class TripCounter {
    private var trips = 0

    fun addTrip() {
        trips += 1
    }

    fun total(): Int {
        return trips
    }
}

// E6: Garage is an `object`: there is exactly one in the whole program.
//     add() puts a car in the garage, count() says how many are inside.
object Garage {
    private val cars = mutableListOf<Car>()

    fun add(car: Car) {
        cars.add(car)
    }

    fun count(): Int {
        return cars.size
    }

    fun clear() = cars.clear()      // done for you; the tests use it
}

// E7: Make Vehicle and Dtc implement Describable, then finish describeAll().
//     Vehicle.describe() -> "Audi, 120500 km"        Dtc.describe() -> "P0300: Random misfire"
interface Describable {
    fun describe(): String
}

class Vehicle(val brand: String, val mileageKm: Int) : Describable {
    override fun describe() = "$brand, $mileageKm km"
}

class Dtc(val code: String, val description: String) : Describable {
    override fun describe() = "$code: $description"
}

fun describeAll(items: List<Describable>): List<String> {
    return items.map { it.describe() }
}

// E8: No !! allowed.
//     lengthOrZero: the length of text, or 0 when it's null
//     displayName:  the nickname if there is one, otherwise the brand
fun lengthOrZero(text: String?): Int {
    return text?.length ?: 0
}

fun displayName(nickname: String?, brand: String): String {
    return nickname ?: brand
}

class W00_Practice {

    /** The type written after the colon, e.g. `val faultCount: Int`. */
    private fun declaredType(property: String): Class<*>? {
        val getter = "get" + property.replaceFirstChar { it.uppercase() }
        return VehicleSnapshot::class.java.methods.first { it.name.startsWith(getter) }.returnType
    }

    @Test
    fun `E1 types`() {
        assertEquals(Int::class.javaPrimitiveType, declaredType("faultCount"), "faultCount")
        assertEquals(Double::class.javaPrimitiveType, declaredType("batteryVoltage"), "batteryVoltage")
        assertEquals(String::class.java, declaredType("vin"), "vin")
        assertEquals(Boolean::class.javaPrimitiveType, declaredType("ignitionOn"), "ignitionOn")
        assertEquals(Long::class.javaPrimitiveType, declaredType("timestampMs"), "timestampMs")
        assertEquals(Byte::class.javaPrimitiveType, declaredType("rawByte"), "rawByte (Byte or UByte)")
    }

    @Test
    fun `E1 values`() {
        val volts = (VehicleSnapshot.batteryVoltage as Number).toDouble()
        val vin = VehicleSnapshot.vin as String
        val timestamp = (VehicleSnapshot.timestampMs as Number).toLong()

        assertTrue((VehicleSnapshot.faultCount as Number).toInt() >= 0, "faultCount can't be negative")
        assertTrue(volts in 9.0..16.0, "a car battery is roughly 9-16 V")
        assertEquals(17, vin.length, "a VIN has 17 characters")
        assertTrue(timestamp > 1_600_000_000_000, "milliseconds since 1970 is a 13-digit number")
    }

    @Test
    fun `E2 predictions`() {
        val max = Int.MAX_VALUE
        assertEquals(7 / 2, Predictions.sevenDividedByTwo)
        assertEquals(7 / 2.0, Predictions.sevenDividedByTwoPointZero)
        assertEquals(max + 1, Predictions.maxIntPlusOne)
        assertEquals((0.1 + 0.2).toString(), Predictions.pointOnePlusPointTwo)
    }

    @Test
    fun `E3 celsiusToFahrenheit`() {
        assertEquals(194.0, celsiusToFahrenheit(90.0), absoluteTolerance = 0.001)
        assertEquals(32.0, celsiusToFahrenheit(0.0), absoluteTolerance = 0.001)
        assertEquals(212.0, celsiusToFahrenheit(100.0), absoluteTolerance = 0.001)
        assertEquals(-40.0, celsiusToFahrenheit(-40.0), absoluteTolerance = 0.001)
    }

    @Test
    fun `E4 coolantTempC and engineRpm`() {
        assertEquals(83, coolantTempC("41 05 7B"))
        assertEquals(0, coolantTempC("41 05 28"))
        assertEquals(-40, coolantTempC("41 05 00"))

        assertEquals(1726, engineRpm("41 0C 1A F8"))
        assertEquals(750, engineRpm("41 0C 0B B8"))
        assertEquals(0, engineRpm("41 0C 00 00"))
    }

    @Test
    fun `E5 TripCounter keeps trips private`() {
        val counter = TripCounter()
        counter.addTrip()
        counter.addTrip()
        counter.addTrip()
        assertEquals(3, counter.total())

        // counter.trips = -5     // <- uncomment once trips is private: compile error. Then comment it out again.

        val publicNames = TripCounter::class.java.methods.map { it.name }
        assertFalse("getTrips" in publicNames || "setTrips" in publicNames, "trips can still be used from outside - make it private")
    }

    @Test
    fun `E6 Garage`() {
        Garage.clear()
        assertEquals(0, Garage.count())

        Garage.add(Car("WVWZZZ1KZAW000001", "Audi", 120_500))
        Garage.add(Car("TMBZZZ1Z0B0000001", "Skoda", 15))
        assertEquals(2, Garage.count())

        val sameGarage = Garage
        assertEquals(2, sameGarage.count(), "there is only one Garage")
        Garage.clear()
    }

    @Test
    fun `E7 Describable`() {
        // Stored as Any so this file compiles before you've finished the exercise
        val vehicle: Any = Vehicle("Audi", 120_500)
        val dtc: Any = Dtc("P0300", "Random misfire")

        val v = assertIs<Describable>(vehicle, "Vehicle doesn't implement Describable yet")
        val d = assertIs<Describable>(dtc, "Dtc doesn't implement Describable yet")
        assertEquals("Audi, 120500 km", v.describe())
        assertEquals("P0300: Random misfire", d.describe())
        assertEquals(listOf("Audi, 120500 km", "P0300: Random misfire"), describeAll(listOf(v, d)))
    }

    @Test
    fun `E8 null safety without !!`() {
        assertEquals(17, lengthOrZero("WVWZZZ1KZAW000001"))
        assertEquals(0, lengthOrZero(null))
        assertEquals("Blue Lightning", displayName("Blue Lightning", "Audi"))
        assertEquals("Audi", displayName(null, "Audi"))
    }
}
