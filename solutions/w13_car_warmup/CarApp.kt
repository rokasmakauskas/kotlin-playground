package w13_car_warmup

class CarApp(private val carRepository: CarRepository) {

    fun handle(command: String): List<String> {
        val cars = carRepository.fetchCars()
            .mapNotNull { it.toCar() }
            .sortedWith(compareBy({ it.brand }, { it.model }))

        return when {
            command == "list" -> cars.map { carLine(it) }
            command.startsWith("brand ") -> {
                val brand = command.removePrefix("brand ")
                cars.filter { it.brand.equals(brand, ignoreCase = true) }
                    .map { carLine(it) }
                    .ifEmpty { listOf("No cars found") }
            }
            command == "special" -> cars.mapNotNull { car ->
                car.specialFeature?.let { "${car.brand} ${car.model}: $it" }
            }
            else -> listOf("Unknown command: $command")
        }
    }
}
