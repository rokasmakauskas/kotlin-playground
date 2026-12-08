package w14_car_challenge

open class BasicCar(
    override val brand: String,
    override val model: String,
    override val engine: String,
    override val powerKw: Int?,
) : Car
