package w14_car_challenge

fun main() {
    val carApp = CarApp(HardcodedCarRepository())
    println("Commands: list | brand <name> | engine <type> | power <minKw> | special | stats | exit")
    while (true) {
        print("> ")
        val command = readlnOrNull()?.trim() ?: return
        if (command.equals("exit", ignoreCase = true)) return
        carApp.handle(command).forEach(::println)
    }
}
