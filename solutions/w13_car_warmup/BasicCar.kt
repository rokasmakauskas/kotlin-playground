package w13_car_warmup

data class BasicCar(
    override val brand: String,
    override val model: String,
    override val powerKw: Int?,
) : Car
