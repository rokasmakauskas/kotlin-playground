package w13_car_warmup

class CarApp(private val carRepository: CarRepository) {

    fun handle(command: String): List<String> {
        val typed = command.trim()
        val keyword = typed.substringBefore(' ').lowercase()
        val argument = typed.substringAfter(' ', "").trim()

//        println("my command: $command")
//        println("key: $keyword")
//        println("argument: $argument")
//
        val cars = carRepository.fetchCars()
            .mapNotNull { rawCar -> rawCar.toCar() }
            .sortedWith(compareBy({ car -> car.brand }, { car -> car.model }))

        return when {
            keyword == "list" -> cars.map { carLine(it) }

            keyword == "brand" ->
                cars.filter { it.brand.equals(argument, ignoreCase = true) }
                    .map { carLine(it) }
                    .ifEmpty { listOf("No cars found") }

            keyword == "special" ->
                cars.mapNotNull { car ->
                    car.special?.let { "${car.brand} ${car.model}: $it" }
                }

            else -> listOf("Unknown command: $command")
        }
//
//        val typed = command.trim()
//        val keyword = typed.substringBefore(' ').lowercase()
//        val argument = typed.substringAfter(' ', "").trim()
//        println("keyword $keyword")
//        println("argument $argument")
//
//        val cars = carRepository.fetchCars()
//            .mapNotNull  { rawCar -> rawCar.toCar() }
//            .sortedWith(compareBy({ car -> car.brand }, { car -> car.model }))
//
//        return when {
//            command == "list" -> cars.map { carLine(it) }
//            command.startsWith("brand ") -> {
//                val brand = command.removePrefix("brand ")
//                cars.filter { it.brand.equals(brand, ignoreCase = true) }
//                    .map { carLine(it) }
//                    .ifEmpty { listOf("No cars found") }
//            }
//            command == "special" -> cars.mapNotNull { car ->
//                car.special?.let { "${car.brand} ${car.model}: $it" }
//            }
//            else -> listOf("Unknown command: $command")
//        }
    }


    fun carLine(car: Car): String {
        val power = car.powerKw?.let { "$it kW" } ?: "power unknown"
        return "${car.brand} ${car.model} ($power)"
    }
}


