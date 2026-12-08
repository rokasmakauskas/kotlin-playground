# Kotlin Playground — mobile team workshops

A plain Kotlin (JVM) project for hands-on Kotlin and Android-architecture practice.
There is no emulator and no Android SDK, so every exercise runs as a **unit test in about a second**.

## Open & run

1. Android Studio → **File › Open…** → select this `kotlin-playground` folder → wait for Gradle sync.
   (IntelliJ IDEA works too.)
2. Open any file in `src/test/kotlin/…` and click the green **▶** next to a class or a test.
3. Free experiments: `src/main/kotlin/playground/Playground.kt` → ▶ next to `main()`.

From the terminal:

```bash
./gradlew test --tests "w02_null_safety.*"        # one workshop
./gradlew test --tests "w02_null_safety.W02_Practice"   # only its exercises
./gradlew test                                    # everything (red until all exercises are solved)
./gradlew test -Psolutions                        # trainer: run the solved versions (all green)
./gradlew run                                     # run Playground.kt
```

Requires JDK 21 (Android Studio's bundled JDK is fine). Versions match the main app:
Kotlin 2.4.21, Gradle 9.8.2, coroutines 1.11.0, JUnit 6.

## How each workshop file works

Every topic is **one file** with two test classes:

| Class        | What it is |
|--------------|------------|
| `Wxx_Learn`    | Green tests that each show one concept, with comments. Read them, change values, uncomment the lines marked `<- compile error` and see what the compiler says. |
| `Wxx_Practice` | Exercises. Code to write sits right above the tests, marked `E1`, `E2`… Replace every `TODO("Your turn!")` (or fix the buggy code) until the test turns green. |

Solved versions of every file are in `solutions/` (same paths). They're not compiled unless you pass `-Psolutions`.

To reset exercises after a session, put the project in git first (`git init && git add . && git commit -m start`) and `git checkout src/test` afterwards.

## Workshops

| #  | Folder | Topics | Exercises |
|----|--------|--------|-----------|
| 00 | `w00_programming_basics` | *Start here if you've never coded.* How code runs, bits/bytes/hex, number types and their memory size, beginner surprises (division, overflow, decimals), boxing & generic types, functions, classes & objects, public/private/protected/internal, object & companion, interfaces & abstract classes | 8 |
| 01 | `w01_basics` | val/var, types, string templates, if/when as expressions, ranges, default & named args, == vs ===, Unit/Any/Nothing | 5 |
| 02 | `w02_null_safety` | `?`, `?.`, `?:`, smart casts, why `!!` is a smell, let, `as?`, lateinit vs lazy, mapNotNull | 6 |
| 03 | `w03_collections` | List / Set / Map, read-only vs mutable, map/filter/find/groupBy/associateBy/partition, list vs map lookup, sequences | 6 |
| 04 | `w04_classes` | constructors & init, getters/setters, private set, open/override, abstract, interfaces with default methods, composition | 3 |
| 05 | `w05_special_classes` | data class (equals, copy, destructuring), enum, sealed + exhaustive when, object, companion, value class | 5 |
| 06 | `w06_lambdas` | function types, higher-order functions, trailing lambdas, `::` references, closures, extensions, let/apply/also/run/with | 7 |
| 07 | `w07_immutability` | shared mutable state bugs, copy(), nested updates, immutable list updates, StateFlow + update {} | 5 |
| 08 | `w08_coroutines` | suspend, launch vs async, withContext & injected dispatchers, structured concurrency, cancellation, supervisorScope, timeouts, runTest virtual time | 5 |
| 09 | `w09_flow` | cold Flow, operators, StateFlow vs SharedFlow, combine, catch, debounce | 5 |
| 10 | `w10_generics_delegation` | generics, constraints, `out`/Nothing, reified, property delegates, interface delegation (`by`) — *optional/advanced* | 5 |
| 11 | `w11_architecture` | UI → ViewModel → Repository → API, sealed UiState, one-time events, fakes, testing ViewModels with `setMain` | 4 (7 tests) |
| 12 | `w12_fix_the_ai_code` | Code review: six "looks fine" functions with typical AI bugs (`!!`, int division, `first()`, concurrent modification, mutable state in StateFlow, GlobalScope) | 6 |
| 13 | `w13_car_warmup` | *Solved together, no Learn part.* Raw car records with missing/null fields → design a `Car` interface and a Tesla class that overrides a property, three typed commands. One class per file. Console app: ▶ next to `main()` in `CarConsole.kt` | 4 tests |
| 14 | `w14_car_challenge` | *Challenge, no Learn part.* Same idea as W13 without the steps: more brands, more commands, you design the interface and brand classes yourself | 8 tests |

## About the ViewModel in W11

`src/main/kotlin/androidx_lite/ViewModel.kt` is a ~20-line stand-in for `androidx.lifecycle.ViewModel`
with the same `viewModelScope` / `onCleared()` behaviour (it runs on `Dispatchers.Main`, so tests need
`Dispatchers.setMain` exactly like in the real app). Code written against it moves to the app by
swapping the import.

## Trainer tips

- **Format:** ~10 min live walkthrough of the Learn tests, then 45–60 min pairing on Practice, then 15 min reviewing solutions together.
- **Pair them up:** one types, one explains. Swap every exercise.
- **AI rules for the session:** AI autocomplete off while solving. Afterwards, ask the AI for its solution and compare — W12 is built around that.
- **Read the red test first.** The failure message tells you what's wrong more often than people expect.
- Good stretch task for any workshop: "add one more test that would catch a bug in your solution".
