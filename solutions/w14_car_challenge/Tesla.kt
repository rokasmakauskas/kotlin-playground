package w14_car_challenge

class Tesla(model: String, engine: String, powerKw: Int?, private val onePedalDriving: Boolean) :
    BasicCar("Tesla", model, engine, powerKw) {
    override val specialFeature: String? get() = "one pedal driving".takeIf { onePedalDriving }
}
