package w14_car_challenge

class Audi(model: String, engine: String, powerKw: Int?, private val quattro: Boolean) :
    BasicCar("Audi", model, engine, powerKw) {
    override val specialFeature: String? get() = "quattro all-wheel drive".takeIf { quattro }
}
