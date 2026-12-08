package w14_car_challenge

class FakeCarRepository(private val rawCars: List<RawCar>) : CarRepository {
    override fun fetchCars(): List<RawCar> = rawCars
}
