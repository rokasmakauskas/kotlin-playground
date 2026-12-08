package playground

/*
 * Free playground. Write anything here and press the green ▶ next to `main`.
 * Nothing is tested — use it to try ideas from the workshops.
 */

data class Vehicle(val brand: String, val model: String, val year: Int)

fun main() {
    val garage = listOf(
        Vehicle("VW", "Golf", 2019),
        Vehicle("Audi", "A4", 2008),
        Vehicle("Skoda", "Octavia", 2021),
    )

    val newest = garage.maxBy { it.year }
    println("Newest car: ${newest.brand} ${newest.model}")

    garage
        .sortedBy { it.year }
        .forEach { println("${it.year}  ${it.brand} ${it.model}") }
}
