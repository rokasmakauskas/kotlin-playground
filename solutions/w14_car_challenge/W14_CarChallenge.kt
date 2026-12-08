package w14_car_challenge

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/*
 * ============================================================================
 *  WORKSHOP 14 — Challenge: the car catalogue
 * ============================================================================
 *
 *  No Learn section this time. You get raw data and a spec. The design is yours.
 *
 *  A backend sends you cars as raw records (`RawCar` = Map<String, Any?>).
 *  You do not know how many cars or which brands will arrive.
 *
 *  Keys every record should have:
 *      "brand"   String   e.g. "Tesla"
 *      "model"   String   e.g. "Model 3"
 *      "engine"  String   "petrol" | "diesel" | "electric" | "hybrid"  (always present)
 *      "powerKw" Int      can be null or missing -> power is unknown
 *
 *  Keys only some brands have (can also be null or missing -> treat as "no"):
 *      Tesla       "onePedalDriving" Boolean   special feature text: "one pedal driving"
 *      Audi        "quattro"         Boolean   special feature text: "quattro all-wheel drive"
 *      Volkswagen  "dsgGearbox"      Boolean   special feature text: "DSG gearbox"
 *  Any other brand is a normal car with no special feature.
 *
 *  A record without a brand or without a model is broken: skip it everywhere.
 *
 *  ---------------------------------------------------------------------------
 *  YOUR JOB
 *  ---------------------------------------------------------------------------
 *  1. Turn the raw records into your own types. Rules of the challenge:
 *       - one interface (or abstract class) that describes what every car has
 *       - a separate class for Tesla, Audi and Volkswagen that OVERRIDES the special feature
 *       - no `!!`, and no raw Map outside the code that converts it
 *       - one class or interface per file, named after it (Tesla.kt, ...). Create the files
 *         in this folder, next to CarApp.kt
 *  2. Implement `CarApp.handle(command)`. It returns the lines to print.
 *     Commands are case-insensitive and may have spaces around them.
 *
 *     Command          Output
 *     ---------------  -------------------------------------------------------------
 *     list             every car
 *     brand <name>     cars of that brand (brand name is case-insensitive)
 *     engine <type>    cars with that engine type
 *     power <minKw>    cars with at least that power; unknown power does not count.
 *                      Not a number -> one line: "Invalid number: <what was typed>"
 *     special          cars whose special feature is on, as "<brand> <model>: <feature text>"
 *     stats            one line per brand: "<brand> (<car count>): average power <n> kW"
 *                      average of the KNOWN powers, rounded to the nearest whole number;
 *                      no known power at all -> "<brand> (<car count>): average power unknown"
 *     anything else    one line: "Unknown command: <what was typed>"
 *
 *     A car line looks like:   "Tesla Model 3 (electric, 208 kW)"
 *     With unknown power:      "Tesla Model S (electric, power unknown)"
 *     Cars are always sorted by brand, then by model. Stats are sorted by brand.
 *     When list / brand / engine / power / special finds nothing -> one line: "No cars found"
 *
 *  Given code in this folder, do not change: RawCar.kt, CarRepository.kt,
 *  HardcodedCarRepository.kt. Your starting point is CarApp.kt.
 *
 *  Try it by hand: press the green ▶ next to `main()` in CarConsole.kt.
 *  Done when: all tests in W14_Practice are green AND the rules in point 1 are followed.
 * ============================================================================
 */

class W14_Practice {

    private val carApp = CarApp(HardcodedCarRepository())

    @Test
    fun `E1 list shows every valid car sorted by brand and model`() {
        assertEquals(
            listOf(
                "Audi A3 (petrol, power unknown)",
                "Audi A4 (diesel, 140 kW)",
                "Audi Q5 (hybrid, 220 kW)",
                "Dacia Duster (petrol, power unknown)",
                "Skoda Octavia (diesel, 110 kW)",
                "Tesla Model 3 (electric, 208 kW)",
                "Tesla Model S (electric, power unknown)",
                "Tesla Model Y (electric, 220 kW)",
                "Toyota Prius (hybrid, 90 kW)",
                "Volkswagen Golf (petrol, 110 kW)",
                "Volkswagen ID.4 (electric, 150 kW)",
                "Volkswagen Passat (diesel, 140 kW)",
            ),
            carApp.handle("list"),
        )
    }

    @Test
    fun `E2 brand filters by brand, ignoring case and extra spaces`() {
        val teslas = listOf(
            "Tesla Model 3 (electric, 208 kW)",
            "Tesla Model S (electric, power unknown)",
            "Tesla Model Y (electric, 220 kW)",
        )
        assertEquals(teslas, carApp.handle("brand Tesla"))
        assertEquals(teslas, carApp.handle("  BRAND tesla  "))
        assertEquals(listOf("Skoda Octavia (diesel, 110 kW)"), carApp.handle("brand skoda"))
        assertEquals(listOf("No cars found"), carApp.handle("brand Ferrari"))
    }

    @Test
    fun `E3 engine filters by engine type`() {
        assertEquals(
            listOf("Audi Q5 (hybrid, 220 kW)", "Toyota Prius (hybrid, 90 kW)"),
            carApp.handle("engine hybrid"),
        )
        assertEquals(listOf("No cars found"), carApp.handle("engine hydrogen"))
    }

    @Test
    fun `E4 power keeps cars with at least that power and drops unknown power`() {
        assertEquals(
            listOf(
                "Audi Q5 (hybrid, 220 kW)",
                "Tesla Model 3 (electric, 208 kW)",
                "Tesla Model Y (electric, 220 kW)",
                "Volkswagen ID.4 (electric, 150 kW)",
            ),
            carApp.handle("power 150"),
        )
        assertEquals(listOf("No cars found"), carApp.handle("power 500"))
        assertEquals(listOf("Invalid number: fast"), carApp.handle("power fast"))
    }

    @Test
    fun `E5 special shows only cars whose brand feature is on`() {
        assertEquals(
            listOf(
                "Audi A4: quattro all-wheel drive",
                "Audi Q5: quattro all-wheel drive",
                "Tesla Model 3: one pedal driving",
                "Volkswagen Golf: DSG gearbox",
            ),
            carApp.handle("special"),
        )
    }

    @Test
    fun `E6 stats shows average known power per brand`() {
        assertEquals(
            listOf(
                "Audi (3): average power 180 kW",
                "Dacia (1): average power unknown",
                "Skoda (1): average power 110 kW",
                "Tesla (3): average power 214 kW",
                "Toyota (1): average power 90 kW",
                "Volkswagen (3): average power 133 kW",
            ),
            carApp.handle("stats"),
        )
    }

    @Test
    fun `E7 unknown command`() {
        assertEquals(listOf("Unknown command: fly"), carApp.handle("fly"))
    }

    @Test
    fun `E8 works with any data, not only the hardcoded cars`() {
        val otherCarApp = CarApp(
            FakeCarRepository(
                listOf(
                    mapOf("brand" to "Volvo", "model" to "XC60", "engine" to "hybrid", "powerKw" to 101, "quattro" to true),
                    mapOf("brand" to "Volvo", "model" to "V60", "engine" to "diesel", "powerKw" to 100),
                    mapOf("brand" to "Tesla", "model" to "Roadster", "engine" to "electric", "onePedalDriving" to true),
                ),
            ),
        )

        assertEquals(
            listOf(
                "Tesla Roadster (electric, power unknown)",
                "Volvo V60 (diesel, 100 kW)",
                "Volvo XC60 (hybrid, 101 kW)",
            ),
            otherCarApp.handle("list"),
        )
        assertEquals(listOf("Tesla Roadster: one pedal driving"), otherCarApp.handle("special"))
        assertEquals(
            listOf("Tesla (1): average power unknown", "Volvo (2): average power 101 kW"),
            otherCarApp.handle("stats"),
        )
        assertEquals(listOf("No cars found"), CarApp(FakeCarRepository(emptyList())).handle("list"))
    }
}
