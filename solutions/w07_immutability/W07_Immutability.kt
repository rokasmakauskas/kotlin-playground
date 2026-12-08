package w07_immutability

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotSame
import kotlin.test.assertTrue

/*
 * ============================================================================
 *  WORKSHOP 07 — Immutability and state
 * ============================================================================
 *  Shared mutable objects · copy() · updating nested data · updating lists
 *  "immutable" data classes that aren't · StateFlow + update { }
 *
 *  Why it matters on Android: Compose and StateFlow redraw the UI only when
 *  they see a NEW value. Mutating an object in place = UI does not update.
 * ============================================================================
 */

class MutableVehicle(var name: String, var mileage: Int)

data class VehicleInfo(val name: String, val mileage: Int)
data class Owner(val name: String, val vehicle: VehicleInfo)

data class Item(val id: Int, val title: String, val selected: Boolean = false)

class W07_Learn {

    @Test
    fun `L1 shared mutable objects cause surprises`() {
        val vehicle = MutableVehicle("Golf", 1000)
        val shownOnDashboard = vehicle          // NOT a copy — same object
        val shownInHistory = vehicle

        shownOnDashboard.mileage = 99_999       // one screen edits it...

        assertEquals(99_999, shownInHistory.mileage)   // ...and the other screen changed too!
    }

    @Test
    fun `L2 immutable data + copy creates a new version`() {
        val v1 = VehicleInfo("Golf", 1000)
        val v2 = v1.copy(mileage = 1500)

        assertEquals(1000, v1.mileage)          // old version untouched
        assertEquals(1500, v2.mileage)
        assertNotSame(v1, v2)
    }

    @Test
    fun `L3 updating nested data`() {
        val owner = Owner("Ana", VehicleInfo("Golf", 1000))

        val updated = owner.copy(vehicle = owner.vehicle.copy(mileage = 2000))

        assertEquals(1000, owner.vehicle.mileage)
        assertEquals(2000, updated.vehicle.mileage)
    }

    @Test
    fun `L4 updating lists without mutating them`() {
        val items = listOf(Item(1, "Engine"), Item(2, "ABS"))

        val added = items + Item(3, "Airbag")
        val removed = items.filterNot { it.id == 1 }
        val changed = items.map { if (it.id == 2) it.copy(selected = true) else it }

        assertEquals(2, items.size)                 // original never changes
        assertEquals(3, added.size)
        assertEquals(listOf(Item(2, "ABS")), removed)
        assertTrue(changed[1].selected)
        assertFalse(items[1].selected)
    }

    @Test
    fun `L5 a data class with a MutableList inside is NOT immutable`() {
        data class Basket(val items: MutableList<String>)

        val original = Basket(mutableListOf("Oil"))
        val copy = original.copy()                  // copy() is SHALLOW: the list is shared!
        copy.items.add("Filter")

        assertEquals(listOf("Oil", "Filter"), original.items)   // surprise
        // Fix: use List<String> and create new lists: copy(items = items + "Filter")
    }

    @Test
    fun `L6 StateFlow only emits when it gets a new, different value`() = runTest {
        val state = MutableStateFlow(listOf("P0300"))
        val seen = mutableListOf<List<String>>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { state.toList(seen) }

        state.update { it + "P0171" }               // new list -> emitted
        state.update { it + "U0100" }               // new list -> emitted
        state.value = listOf("P0300", "P0171", "U0100")   // EQUAL to current -> NOT emitted

        assertEquals(3, seen.size)                  // initial + 2 updates
        // We'll see the broken version (mutating a list inside StateFlow) in W12.
    }
}

/* ============================================================================
 *  PRACTICE — never mutate the input, always return a new value
 * ============================================================================ */

data class DiagnosticsState(
    val vehicleName: String,
    val faults: List<String> = emptyList(),
    val isScanning: Boolean = false,
)

// E1: Return a new state with the fault added at the end. Original must stay the same.
fun addFault(state: DiagnosticsState, fault: String): DiagnosticsState {
    return state.copy(faults = state.faults + fault)
}

// E2: Return a new Owner whose vehicle has the new name.
fun renameVehicle(owner: Owner, newName: String): Owner {
    return owner.copy(vehicle = owner.vehicle.copy(name = newName))
}

// E3: Return a new list where the item with this id has `selected` flipped. Others unchanged.
fun toggleSelected(items: List<Item>, id: Int): List<Item> {
    return items.map { if (it.id == id) it.copy(selected = !it.selected) else it }
}

// E4: This is buggy: it changes the original Settings. Fix it.
//     Tip: you need to change the TYPE of `favorites` too, and use copy().
data class Settings(
    val units: String,
    val favorites: List<String>,
)

fun withFavorite(settings: Settings, favorite: String): Settings {
    return settings.copy(favorites = settings.favorites + favorite)
}

// E5: A small state holder (this is what a ViewModel looks like inside).
//     - state is exposed as read-only StateFlow (already done)
//     - startScan(): isScanning = true, faults cleared
//     - onFaultFound(code): adds the code to faults
//     - finishScan(): isScanning = false
//     Tip: _state.update { it.copy(...) }
class DiagnosticsStateHolder(vehicleName: String) {
    private val _state = MutableStateFlow(DiagnosticsState(vehicleName))
    val state: StateFlow<DiagnosticsState> = _state.asStateFlow()

    fun startScan() {
        _state.update { it.copy(isScanning = true, faults = emptyList()) }
    }

    fun onFaultFound(code: String) {
        _state.update { it.copy(faults = it.faults + code) }
    }

    fun finishScan() {
        _state.update { it.copy(isScanning = false) }
    }
}

class W07_Practice {

    @Test
    fun `E1 addFault`() {
        val original = DiagnosticsState("Golf", faults = listOf("P0300"))
        val updated = addFault(original, "P0171")
        assertEquals(listOf("P0300"), original.faults)
        assertEquals(listOf("P0300", "P0171"), updated.faults)
        assertEquals("Golf", updated.vehicleName)
    }

    @Test
    fun `E2 renameVehicle`() {
        val owner = Owner("Ana", VehicleInfo("Golf", 1000))
        val updated = renameVehicle(owner, "Golfie")
        assertEquals("Golf", owner.vehicle.name)
        assertEquals(Owner("Ana", VehicleInfo("Golfie", 1000)), updated)
    }

    @Test
    fun `E3 toggleSelected`() {
        val items = listOf(Item(1, "Engine"), Item(2, "ABS", selected = true))
        val result = toggleSelected(items, 1)
        assertEquals(listOf(Item(1, "Engine", true), Item(2, "ABS", true)), result)
        assertEquals(items, toggleSelected(result, 1), "toggling twice gives the original back")
        assertFalse(items[0].selected, "original list must not change")
    }

    @Test
    fun `E4 withFavorite does not touch the original`() {
        val original = Settings("km", mutableListOf("Golf"))
        val updated = withFavorite(original, "Passat")
        assertEquals(listOf("Golf"), original.favorites)
        assertEquals(listOf("Golf", "Passat"), updated.favorites)
    }

    @Test
    fun `E5 state holder`() {
        val holder = DiagnosticsStateHolder("Golf")
        holder.onFaultFound("OLD")
        holder.startScan()
        assertEquals(DiagnosticsState("Golf", emptyList(), isScanning = true), holder.state.value)

        holder.onFaultFound("P0300")
        holder.onFaultFound("U0100")
        holder.finishScan()
        assertEquals(DiagnosticsState("Golf", listOf("P0300", "U0100"), isScanning = false), holder.state.value)
    }
}
