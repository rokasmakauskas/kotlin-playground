package w14_car_challenge

interface CarRepository {
    fun fetchCars(): List<RawCar>
}
