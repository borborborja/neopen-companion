package net.micapum.neopen.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.testTagsAsResourceId
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import net.micapum.neopen.app.ui.AppRoot
import net.micapum.neopen.app.ui.MainViewModel
import net.micapum.neopen.app.ui.ProvideDocumentPicker
import net.micapum.neopen.app.widget.EXTRA_OPEN_NOTEBOOK
import net.micapum.neopen.app.widget.EXTRA_OPEN_PAGE
import net.micapum.neopen.app.widget.EXTRA_OPEN_TAB

internal data class WidgetTarget(val tab: String?, val notebookId: String?, val pageId: String?)

class MainActivity : ComponentActivity() {
    private var widgetTarget by mutableStateOf<WidgetTarget?>(null)

    private fun readWidgetTarget(intent: Intent) {
        val tab = intent.getStringExtra(EXTRA_OPEN_TAB)
        val notebook = intent.getStringExtra(EXTRA_OPEN_NOTEBOOK)
        val page = intent.getStringExtra(EXTRA_OPEN_PAGE)
        if (tab != null || notebook != null || page != null) widgetTarget = WidgetTarget(tab, notebook, page)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        readWidgetTarget(intent)
    }

    @OptIn(androidx.compose.ui.ExperimentalComposeUiApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Edge-to-edge: barras transparentes; los iconos los ajustamos según el tema.
        enableEdgeToEdge()
        // Al girar la pantalla se restaura la navegación actual, sin repetir el salto del widget.
        if (savedInstanceState == null) readWidgetTarget(intent)
        setContent {
            val vm: MainViewModel = viewModel()
            val settings by vm.initialSettings.collectAsStateWithLifecycle()
            val dark = when (settings?.themeMode) {
                "dark" -> true
                "light" -> false
                else -> isSystemInDarkTheme()
            }
            // Iconos de las barras del sistema según el tema efectivo.
            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !dark
                controller.isAppearanceLightNavigationBars = !dark
            }
            MaterialTheme(colorScheme = if (dark) NightColors else DayColors) {
                Surface(modifier = Modifier.fillMaxSize().semantics { testTagsAsResourceId = true }) {
                    ProvideDocumentPicker {
                        AppRoot(vm, widgetTarget, onTargetHandled = { widgetTarget = null })
                    }
                }
            }
        }
    }
}

// Azul de la marca neopen, con fondos neutros para que destaque la tinta.
internal val DayColors = lightColorScheme(
    primary = Color(0xFF3154BC), onPrimary = Color.White,
    primaryContainer = Color(0xFFE0E8FF), onPrimaryContainer = Color(0xFF142F78),
    secondary = Color(0xFF42557F), secondaryContainer = Color(0xFFDEE7FF), onSecondaryContainer = Color(0xFF203971),
    background = Color(0xFFF5F7FC), surface = Color(0xFFF5F7FC), surfaceTint = Color(0xFF3154BC),
    onSurface = Color(0xFF17223A), onSurfaceVariant = Color(0xFF52617A),
    surfaceVariant = Color(0xFFEBEFF8), surfaceContainer = Color(0xFFEDF1FB),
    surfaceContainerLow = Color(0xFFF2F5FB), surfaceContainerHigh = Color(0xFFE7ECF7),
    surfaceContainerHighest = Color(0xFFE2E9F6), outlineVariant = Color(0xFFD8E0EF), outline = Color(0xFF778399),
)
internal val NightColors = darkColorScheme(
    primary = Color(0xFFAFC6FF), onPrimary = Color(0xFF102C70),
    primaryContainer = Color(0xFF284580), onPrimaryContainer = Color(0xFFE1EAFF),
    secondary = Color(0xFFBBC9EE), secondaryContainer = Color(0xFF293F69), onSecondaryContainer = Color(0xFFDDE7FF),
    background = Color(0xFF10151F), surface = Color(0xFF10151F), surfaceTint = Color(0xFFAFC6FF),
    onSurface = Color(0xFFE6ECFA), onSurfaceVariant = Color(0xFFB4C0D6),
    surfaceVariant = Color(0xFF293345), surfaceContainer = Color(0xFF1E293B),
    surfaceContainerLowest = Color(0xFF182131), surfaceContainerLow = Color(0xFF1C2535),
    surfaceContainerHigh = Color(0xFF242F41), surfaceContainerHighest = Color(0xFF2C374B),
    outlineVariant = Color(0xFF354059), outline = Color(0xFF8794AC),
)
