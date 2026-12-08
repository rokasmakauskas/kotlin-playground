package w14_car_challenge

class Volkswagen(model: String, engine: String, powerKw: Int?, private val dsgGearbox: Boolean) :
    BasicCar("Volkswagen", model, engine, powerKw) {
    override val specialFeature: String? get() = "DSG gearbox".takeIf { dsgGearbox }
}
