package w11_architecture

import androidx_lite.ViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse

/*
 * ============================================================================
 *  WORKSHOP 11 — Android architecture: Repository + ViewModel + UI state
 * ============================================================================
 *
 *   ┌──────────────┐  events (clicks)   ┌─────────────┐  suspend calls  ┌────────────┐     ┌────────────┐
 *   │  UI          │ ─────────────────▶ │  ViewModel  │ ──────────────▶ │ Repository │ ──▶ │ API / DB / │
 *   │ (Compose)    │ ◀───────────────── │ StateFlow   │ ◀────────────── │ (caching)  │ ◀── │ Bluetooth  │
 *   └──────────────┘   state (UiState)  └─────────────┘     data        └────────────┘     └────────────┘
 *
 *  Unidirectional data flow: state goes DOWN, events go UP.
 *
 *  Android facts to remember:
 *   - Rotating the phone DESTROYS and RECREATES the Activity. The ViewModel SURVIVES.
 *     -> keep screen state in the ViewModel, not in the Activity/Composable.
 *   - NEVER keep an Activity, Fragment, View or Context in a ViewModel -> memory leak.
 *   - viewModelScope is cancelled when the screen is closed for good -> no leaked work.
 *   - In Compose:  val state by viewModel.uiState.collectAsStateWithLifecycle()
 *                  when (state) { Loading -> Spinner(); is Content -> List(...); is Error -> ... }
 *   - The ViewModel has no Android imports -> it can be unit tested on the JVM, like here.
 *
 *  This project uses `androidx_lite.ViewModel` (src/main/kotlin) — a tiny copy of the real one.
 * ============================================================================
 */

// ----- Learn example: a whole feature in a few lines ---------------------------------------------

interface VehicleApi {
    suspend fun fetchVehicleName(vin: String): String
}

sealed interface VehicleUiState {
    data object Loading : VehicleUiState
    data class Loaded(val name: String) : VehicleUiState
    data class Failed(val message: String) : VehicleUiState
}

class VehicleViewModel(private val api: VehicleApi) : ViewModel() {
    private val _state = MutableStateFlow<VehicleUiState>(VehicleUiState.Loading)
    val state: StateFlow<VehicleUiState> = _state.asStateFlow()     // UI can read, not write

    fun load(vin: String) {
        _state.value = VehicleUiState.Loading
        viewModelScope.launch {
            _state.value = try {
                VehicleUiState.Loaded(api.fetchVehicleName(vin))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                VehicleUiState.Failed(e.message ?: "Unknown error")
            }
        }
    }
}

// A FAKE is a simple, controllable implementation used in tests instead of the real network
class FakeVehicleApi(private val result: String? = "Golf") : VehicleApi {
    var finishedCalls = 0
    override suspend fun fetchVehicleName(vin: String): String {
        delay(1_000)
        finishedCalls++
        return result ?: throw IllegalStateException("Vehicle $vin not found")
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class W11_Learn {

    // viewModelScope uses Dispatchers.Main. There is no Main thread in unit tests,
    // so we replace it with a test dispatcher before each test and restore it after.
    @BeforeEach
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `L0 without setMain a ViewModel crashes in unit tests`() {
        Dispatchers.resetMain()
        assertFailsWith<IllegalStateException> { VehicleViewModel(FakeVehicleApi()) }
        // The famous "Module with the Main dispatcher is missing" error. Fix = setMain (see setUp).
    }

    @Test
    fun `L1 test a ViewModel with a fake api`() = runTest {
        val vm = VehicleViewModel(FakeVehicleApi("Golf"))

        vm.load("VIN1")
        assertEquals(VehicleUiState.Loading, vm.state.value)

        advanceUntilIdle()                                     // let the coroutines finish
        assertEquals(VehicleUiState.Loaded("Golf"), vm.state.value)
    }

    @Test
    fun `L2 error path`() = runTest {
        val vm = VehicleViewModel(FakeVehicleApi(result = null))
        vm.load("VIN9")
        advanceUntilIdle()
        assertEquals(VehicleUiState.Failed("Vehicle VIN9 not found"), vm.state.value)
    }

    @Test
    fun `L3 record every state the UI would see`() = runTest {
        val vm = VehicleViewModel(FakeVehicleApi("Passat"))
        val states = mutableListOf<VehicleUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.state.toList(states) }

        vm.load("VIN2")
        advanceUntilIdle()
        assertEquals(listOf(VehicleUiState.Loading, VehicleUiState.Loaded("Passat")), states)
    }

    @Test
    fun `L4 closing the screen cancels the work`() = runTest {
        val api = FakeVehicleApi("Golf")
        val vm = VehicleViewModel(api)
        vm.load("VIN1")

        vm.clear()                     // user left the screen (Android does this for you)
        advanceUntilIdle()

        assertEquals(0, api.finishedCalls)
        assertEquals(VehicleUiState.Loading, vm.state.value)
    }
}

/* ============================================================================
 *  PRACTICE — build the "Fault codes" screen logic
 * ============================================================================ */

enum class Severity { LOW, MEDIUM, HIGH }
data class Fault(val code: String, val description: String, val severity: Severity)

interface FaultApi {                             // talks to the car
    suspend fun readFaults(): List<Fault>
    suspend fun clearFaults()
}

interface FaultRepository {                      // what the ViewModel depends on
    suspend fun getFaults(forceRefresh: Boolean = false): List<Fault>
    suspend fun clearFaults()
}

// E1: Repository with an in-memory cache.
//  - getFaults(): ask the api only if nothing is cached yet or forceRefresh is true
//  - clearFaults(): call api.clearFaults(), then the cache becomes an empty list
class CachedFaultRepository(private val api: FaultApi) : FaultRepository {
    private var cache: List<Fault>? = null

    override suspend fun getFaults(forceRefresh: Boolean): List<Fault> {
        val cached = cache
        if (cached != null && !forceRefresh) return cached
        return api.readFaults().also { cache = it }
    }

    override suspend fun clearFaults() {
        api.clearFaults()
        cache = emptyList()
    }
}

sealed interface FaultsUiState {
    data object Loading : FaultsUiState
    data class Content(val faults: List<Fault>, val filter: Severity? = null) : FaultsUiState
    data class Error(val message: String) : FaultsUiState
}

class FaultsViewModel(private val repository: FaultRepository) : ViewModel() {

    private val _uiState = MutableStateFlow<FaultsUiState>(FaultsUiState.Loading)
    val uiState: StateFlow<FaultsUiState> = _uiState.asStateFlow()

    // One-time events for the UI (snackbar). A Channel keeps them until the UI reads them.
    private val _events = Channel<String>(Channel.BUFFERED)
    val events: Flow<String> = _events.receiveAsFlow()

    private var allFaults: List<Fault> = emptyList()
    private var filter: Severity? = null

    // Helper (already done): shows allFaults, filtered by the current filter
    private fun showContent() {
        val visible = allFaults.filter { filter == null || it.severity == filter }
        _uiState.value = FaultsUiState.Content(visible, filter)
    }

    // E2: loadFaults
    //  - set state to Loading right away
    //  - in viewModelScope: get faults from the repository, store them in allFaults, showContent()
    //  - on error: state = Error(message of the exception, or "Unknown error")
    //  - don't swallow CancellationException!
    fun loadFaults(forceRefresh: Boolean = false) {
        _uiState.value = FaultsUiState.Loading
        viewModelScope.launch {
            try {
                allFaults = repository.getFaults(forceRefresh)
                showContent()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _uiState.value = FaultsUiState.Error(e.message ?: "Unknown error")
            }
        }
    }

    // E3: clearFaults
    //  - call repository.clearFaults() in viewModelScope
    //  - success: allFaults = empty, showContent(), send event "Faults cleared"
    //  - failure: keep the current state, send event "Could not clear faults"
    //  Tip: _events.send("...")
    fun clearFaults() {
        viewModelScope.launch {
            try {
                repository.clearFaults()
                allFaults = emptyList()
                showContent()
                _events.send("Faults cleared")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _events.send("Could not clear faults")
            }
        }
    }

    // E4: setSeverityFilter
    //  - remember the filter (null = show all)
    //  - if faults are currently shown (state is Content), show them again with the new filter
    //  - if we're Loading or in Error, only remember it
    fun setSeverityFilter(severity: Severity?) {
        filter = severity
        if (_uiState.value is FaultsUiState.Content) showContent()
    }
}

// ----- Test doubles -------------------------------------------------------------------------------

val p0300 = Fault("P0300", "Random misfire", Severity.HIGH)
val p0171 = Fault("P0171", "System too lean", Severity.MEDIUM)
val b1000 = Fault("B1000", "Airbag control unit", Severity.LOW)

class FakeFaultApi(private var faults: List<Fault>) : FaultApi {
    var readCalls = 0
    var clearCalls = 0
    override suspend fun readFaults(): List<Fault> { delay(1_000); readCalls++; return faults }
    override suspend fun clearFaults() { delay(500); clearCalls++; faults = emptyList() }
}

class FakeFaultRepository(private var faults: List<Fault>) : FaultRepository {
    var error: Exception? = null
    var clearCalls = 0
    override suspend fun getFaults(forceRefresh: Boolean): List<Fault> {
        delay(1_000)
        error?.let { throw it }
        return faults
    }
    override suspend fun clearFaults() {
        delay(500)
        error?.let { throw it }
        clearCalls++
        faults = emptyList()
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class W11_Practice {

    @BeforeEach
    fun setUp() = Dispatchers.setMain(StandardTestDispatcher())

    @AfterEach
    fun tearDown() = Dispatchers.resetMain()

    @Test
    fun `E1 repository caches faults`() = runTest {
        val api = FakeFaultApi(listOf(p0300, p0171))
        val repo = CachedFaultRepository(api)

        assertEquals(listOf(p0300, p0171), repo.getFaults())
        assertEquals(listOf(p0300, p0171), repo.getFaults())
        assertEquals(1, api.readCalls, "second call should come from the cache")

        repo.getFaults(forceRefresh = true)
        assertEquals(2, api.readCalls, "forceRefresh should ask the api again")
    }

    @Test
    fun `E1 repository clear empties the cache`() = runTest {
        val api = FakeFaultApi(listOf(p0300))
        val repo = CachedFaultRepository(api)
        repo.getFaults()

        repo.clearFaults()
        assertEquals(1, api.clearCalls)
        assertEquals(emptyList(), repo.getFaults())
        assertEquals(1, api.readCalls, "after clearing, the empty cache is used")
    }

    @Test
    fun `E2 loadFaults success`() = runTest {
        val vm = FaultsViewModel(FakeFaultRepository(listOf(p0300, p0171)))
        val states = mutableListOf<FaultsUiState>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.uiState.toList(states) }

        vm.loadFaults()
        advanceUntilIdle()

        assertEquals(listOf(FaultsUiState.Loading, FaultsUiState.Content(listOf(p0300, p0171))), states)
    }

    @Test
    fun `E2 loadFaults error`() = runTest {
        val repo = FakeFaultRepository(listOf(p0300)).apply { error = IllegalStateException("Adapter not connected") }
        val vm = FaultsViewModel(repo)

        vm.loadFaults()
        advanceUntilIdle()

        assertEquals(FaultsUiState.Error("Adapter not connected"), vm.uiState.value)
    }

    @Test
    fun `E3 clearFaults success`() = runTest {
        val repo = FakeFaultRepository(listOf(p0300, p0171))
        val vm = FaultsViewModel(repo)
        val events = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }

        vm.loadFaults()
        advanceUntilIdle()
        vm.clearFaults()
        advanceUntilIdle()

        assertEquals(1, repo.clearCalls)
        assertEquals(FaultsUiState.Content(emptyList()), vm.uiState.value)
        assertEquals(listOf("Faults cleared"), events)
    }

    @Test
    fun `E3 clearFaults failure keeps the list`() = runTest {
        val repo = FakeFaultRepository(listOf(p0300))
        val vm = FaultsViewModel(repo)
        val events = mutableListOf<String>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { vm.events.toList(events) }

        vm.loadFaults()
        advanceUntilIdle()
        repo.error = IllegalStateException("Ignition off")
        vm.clearFaults()
        advanceUntilIdle()

        assertEquals(FaultsUiState.Content(listOf(p0300)), vm.uiState.value)
        assertEquals(listOf("Could not clear faults"), events)
    }

    @Test
    fun `E4 severity filter`() = runTest {
        val vm = FaultsViewModel(FakeFaultRepository(listOf(p0300, p0171, b1000)))

        vm.setSeverityFilter(Severity.HIGH)        // still Loading -> only remembered
        assertEquals(FaultsUiState.Loading, vm.uiState.value)

        vm.loadFaults()
        advanceUntilIdle()
        assertEquals(FaultsUiState.Content(listOf(p0300), Severity.HIGH), vm.uiState.value)

        vm.setSeverityFilter(Severity.LOW)
        assertEquals(FaultsUiState.Content(listOf(b1000), Severity.LOW), vm.uiState.value)

        vm.setSeverityFilter(null)
        assertEquals(FaultsUiState.Content(listOf(p0300, p0171, b1000), null), vm.uiState.value)
        assertFalse(vm.uiState.value is FaultsUiState.Loading)
    }
}
