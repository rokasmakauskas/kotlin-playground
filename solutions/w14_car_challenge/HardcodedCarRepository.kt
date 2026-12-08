package w14_car_challenge

class HardcodedCarRepository : CarRepository {
    override fun fetchCars(): List<RawCar> = listOf(
        mapOf("brand" to "Tesla", "model" to "Model 3", "engine" to "electric", "powerKw" to 208, "onePedalDriving" to true),
        mapOf("brand" to "Volkswagen", "model" to "Golf", "engine" to "petrol", "powerKw" to 110, "dsgGearbox" to true),
        mapOf("brand" to "Audi", "model" to "A4", "engine" to "diesel", "powerKw" to 140, "quattro" to true),
        mapOf("brand" to "Skoda", "model" to "Octavia", "engine" to "diesel", "powerKw" to 110),
        mapOf("brand" to "Tesla", "model" to "Model S", "engine" to "electric", "powerKw" to null, "onePedalDriving" to false),
        mapOf("brand" to null, "model" to "Mystery", "engine" to "petrol", "powerKw" to 300),
        mapOf("brand" to "Volkswagen", "model" to "Passat", "engine" to "diesel", "powerKw" to 140, "dsgGearbox" to false),
        mapOf("brand" to "Audi", "model" to "Q5", "engine" to "hybrid", "powerKw" to 220, "quattro" to true),
        mapOf("brand" to "Dacia", "model" to "Duster", "engine" to "petrol", "powerKw" to null),
        mapOf("brand" to "Tesla", "model" to "Model Y", "engine" to "electric", "powerKw" to 220),
        mapOf("brand" to "Audi", "model" to "A3", "engine" to "petrol", "quattro" to false),
        mapOf("brand" to "Volkswagen", "model" to "ID.4", "engine" to "electric", "powerKw" to 150, "dsgGearbox" to null),
        mapOf("brand" to "Toyota", "engine" to "hybrid", "powerKw" to 72),
        mapOf("brand" to "Toyota", "model" to "Prius", "engine" to "hybrid", "powerKw" to 90),
    )
}
