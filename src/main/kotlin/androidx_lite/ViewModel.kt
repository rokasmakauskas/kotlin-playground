package androidx_lite

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel

/**
 * A tiny stand-in for `androidx.lifecycle.ViewModel`, so this plain Kotlin project can run
 * ViewModel code in fast unit tests without the Android SDK.
 *
 * It behaves like the real one where it matters:
 *  - `viewModelScope` runs on Dispatchers.Main (so tests need Dispatchers.setMain, just like on Android)
 *  - the scope is cancelled when the ViewModel is cleared (screen closed for good)
 *
 * In the real app:  import androidx.lifecycle.ViewModel / androidx.lifecycle.viewModelScope
 */
abstract class ViewModel {

    val viewModelScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    /** Override to release resources. Called once, when the ViewModel is destroyed. */
    protected open fun onCleared() {}

    /** Android calls this for you when the screen goes away. In tests we call it by hand. */
    fun clear() {
        viewModelScope.cancel()
        onCleared()
    }
}
