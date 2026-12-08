package w14_car_challenge

interface Car {
    val brand: String
    val model: String
    val engine: String
    val powerKw: Int?
    val specialFeature: String? get() = null
}
