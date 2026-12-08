package w13_car_warmup

interface Car {
    val brand: String
    val model: String
    val powerKw: Int?
    val specialFeature: String? get() = null
}
