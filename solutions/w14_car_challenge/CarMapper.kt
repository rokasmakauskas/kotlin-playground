package w14_car_challenge

fun RawCar.toCar(): Car? {
    val brand = this["brand"] as? String ?: return null
    val model = this["model"] as? String ?: return null
    val engine = this["engine"] as? String ?: return null
    val powerKw = this["powerKw"] as? Int
    return when (brand) {
        "Tesla" -> Tesla(model, engine, powerKw, this["onePedalDriving"] == true)
        "Audi" -> Audi(model, engine, powerKw, this["quattro"] == true)
        "Volkswagen" -> Volkswagen(model, engine, powerKw, this["dsgGearbox"] == true)
        else -> BasicCar(brand, model, engine, powerKw)
    }
}
