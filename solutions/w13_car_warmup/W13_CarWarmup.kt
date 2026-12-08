package w13_car_warmup

import org.junit.jupiter.api.Test
import kotlin.test.assertEquals

/*
 * ============================================================================
 *  WORKSHOP 13 — Car catalogue warm-up (we solve this one together)
 * ============================================================================
 *
 *  A backend sends cars as raw records (`RawCar` = Map<String, Any?>).
 *  You do not know how many cars or which brands will arrive.
 *
 *      "brand"            String    can be null -> the record is broken, skip it
 *      "model"            String    always present
 *      "powerKw"          Int       can be null or missing -> power is unknown
 *      "onePedalDriving"  Boolean   only Tesla has it; null or missing means "no"
 *
 *  ---------------------------------------------------------------------------
 *  YOUR JOB
 *  ---------------------------------------------------------------------------
 *  1. Turn the raw records into your own types. Rules:
 *       - one interface that describes what every car has, including a special feature
 *       - a separate class for Tesla that OVERRIDES the special feature: "one pedal driving"
 *       - no `!!`, and no raw Map outside the code that converts it
 *       - one class or interface per file, named after it. Create the files in this folder
 *  2. Implement `CarApp.handle(command)`. It returns the lines to print.
 *
 *     Command          Output
 *     ---------------  -------------------------------------------------------------
 *     list             every car
 *     brand <name>     cars of that brand (ignore upper/lower case); none -> "No cars found"
 *     special          cars whose special feature is on, as "<brand> <model>: <feature text>"
 *     anything else    "Unknown command: <what was typed>"
 *
 *     A car line looks like:   "Skoda Octavia (110 kW)"
 *     With unknown power:      "Dacia Duster (power unknown)"
 *     Cars are always sorted by brand, then by model.
 *
 *  Given code in this folder, do not change: RawCar.kt, CarRepository.kt,
 *  HardcodedCarRepository.kt. Your starting point is CarApp.kt.
 *
 *  Try it by hand: press the green ▶ next to `main()` in CarConsole.kt.
 *  Workshop 14 is the same idea with more brands and more commands.
 * ============================================================================
 */

class W13_Practice {

    private val carApp = CarApp(HardcodedCarRepository())

    @Test
    fun `E1 list shows every valid car sorted by brand and model`() {
        assertEquals(
            listOf(
                "Audi A4 (140 kW)",
                "Dacia Duster (power unknown)",
                "Skoda Octavia (110 kW)",
                "Tesla Model 3 (208 kW)",
                "Tesla Model S (power unknown)",
                "Tesla Model Y (220 kW)",
            ),
            carApp.handle("list"),
        )
    }

    @Test
    fun `E2 brand filters by brand, ignoring case`() {
        assertEquals(listOf("Audi A4 (140 kW)"), carApp.handle("brand Audi"))
        assertEquals(listOf("Audi A4 (140 kW)"), carApp.handle("brand audi"))
        assertEquals(
            listOf("Tesla Model 3 (208 kW)", "Tesla Model S (power unknown)", "Tesla Model Y (220 kW)"),
            carApp.handle("brand tesla"),
        )
        assertEquals(listOf("No cars found"), carApp.handle("brand Ferrari"))
    }

    @Test
    fun `E3 special shows only cars whose special feature is on`() {
        assertEquals(listOf("Tesla Model 3: one pedal driving"), carApp.handle("special"))
    }

    @Test
    fun `E4 unknown command`() {
        assertEquals(listOf("Unknown command: fly"), carApp.handle("fly"))
    }
}
