package w13_car_warmup

//fun RawCar.toCar(): Car? {
//    val brand = this["brand"] as? String ?: return null
//    val model = this["model"] as? String ?: return null
//    val powerKw = this["powerKw"] as? Int
//    return if (brand == "Tesla") {
//        Tesla(model, powerKw, onePedalDriving = this["onePedalDriving"] == true)
//    } else {
//        BasicCar(brand, model, powerKw)
//    }
//}