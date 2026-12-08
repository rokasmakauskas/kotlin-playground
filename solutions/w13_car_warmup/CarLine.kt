package w13_car_warmup

fun carLine(car: Car): String {
    val power = car.powerKw?.let { "$it kW" } ?: "power unknown"
    return "${car.brand} ${car.model} ($power)"
}
