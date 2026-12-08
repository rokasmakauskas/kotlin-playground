package w13_car_warmup

class HardcodedCarRepository : CarRepository {
    override fun fetchCars(): List<RawCar> = listOf(
        mapOf("brand" to "Tesla", "model" to "Model 3", "powerKw" to 208, "onePedalDriving" to true),
        mapOf("brand" to "Skoda", "model" to "Octavia", "powerKw" to 110),
        mapOf("brand" to "Tesla", "model" to "Model S", "powerKw" to null, "onePedalDriving" to false),
        mapOf("brand" to null, "model" to "Mystery", "powerKw" to 300),
        mapOf("brand" to "Audi", "model" to "A4", "powerKw" to 140),
        mapOf("brand" to "Dacia", "model" to "Duster"),
        mapOf("brand" to "Tesla", "model" to "Model Y", "powerKw" to 220),
    )
}
