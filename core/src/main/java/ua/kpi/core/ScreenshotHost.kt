package ua.kpi.core

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.OnBackPressedDispatcherOwner
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner

/**
 * «Хост» для рендерингу екранів поза Activity (знімки екранів у тестах, @Preview).
 * У реальному застосунку Activity сама надає Lifecycle, ViewModelStore і
 * OnBackPressedDispatcher; тут їх імітує простий об'єкт, щоб NavHost і viewModel() працювали.
 */
@Composable
fun ScreenshotHost(content: @Composable () -> Unit) {
    val owner = remember { HostOwner() }
    CompositionLocalProvider(
        LocalLifecycleOwner provides owner,
        LocalViewModelStoreOwner provides owner,
        LocalOnBackPressedDispatcherOwner provides owner
    ) {
        content()
    }
}

private class HostOwner : LifecycleOwner, ViewModelStoreOwner, OnBackPressedDispatcherOwner {
    // createUnsafe — без перевірки головного потоку (тести виконуються не в UI-потоці)
    private val registry = LifecycleRegistry.createUnsafe(this).apply { currentState = Lifecycle.State.RESUMED }
    override val lifecycle: Lifecycle get() = registry
    override val viewModelStore: ViewModelStore = ViewModelStore()
    override val onBackPressedDispatcher: OnBackPressedDispatcher = OnBackPressedDispatcher()
}
