package w13_car_warmup

interface CarRepository {
    fun fetchCars(): List<RawCar>
}
