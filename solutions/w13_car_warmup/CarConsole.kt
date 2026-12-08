package w13_car_warmup

fun main() {
    val carApp = CarApp(HardcodedCarRepository())
    println("Commands: list | brand <name> | special | exit")
    while (true) {
        print("> ")
        val command = readlnOrNull()?.trim() ?: return
        if (command == "exit") return
        carApp.handle(command).forEach(::println)
    }
}
