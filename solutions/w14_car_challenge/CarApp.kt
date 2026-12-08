package w14_car_challenge

import kotlin.math.roundToInt

class CarApp(private val carRepository: CarRepository) {

    fun handle(command: String): List<String> {
        val typed = command.trim()
        val keyword = typed.substringBefore(' ').lowercase()
        val argument = typed.substringAfter(' ', "").trim()
        val cars = carRepository.fetchCars()
            .mapNotNull { it.toCar() }
            .sortedWith(compareBy({ it.brand }, { it.model }))

        return when (keyword) {
            "list" -> carLines(cars)
            "brand" -> carLines(cars.filter { it.brand.equals(argument, ignoreCase = true) })
            "engine" -> carLines(cars.filter { it.engine.equals(argument, ignoreCase = true) })
            "power" -> {
                val minimumPowerKw = argument.toIntOrNull() ?: return listOf("Invalid number: $argument")
                carLines(cars.filter { (it.powerKw ?: return@filter false) >= minimumPowerKw })
            }
            "special" -> cars
                .mapNotNull { car -> car.specialFeature?.let { "${car.brand} ${car.model}: $it" } }
                .orNoCarsFound()
            "stats" -> cars.groupBy { it.brand }.map { (brand, brandCars) ->
                val knownPowers = brandCars.mapNotNull { it.powerKw }
                val average = if (knownPowers.isEmpty()) "unknown" else "${knownPowers.average().roundToInt()} kW"
                "$brand (${brandCars.size}): average power $average"
            }
            else -> listOf("Unknown command: $typed")
        }
    }

    private fun carLines(cars: List<Car>): List<String> = cars
        .map { "${it.brand} ${it.model} (${it.engine}, ${it.powerKw?.let { power -> "$power kW" } ?: "power unknown"})" }
        .orNoCarsFound()

    private fun List<String>.orNoCarsFound(): List<String> = ifEmpty { listOf("No cars found") }
}
