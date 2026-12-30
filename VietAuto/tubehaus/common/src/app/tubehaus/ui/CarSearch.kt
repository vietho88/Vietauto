package app.tubehaus.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.staticCompositionLocalOf

// A Presentation cannot summon the phone IME. The host supplies a touch keyboard.
typealias CarSearchKeys = @Composable (String, (String) -> Unit, () -> Unit, () -> Unit) -> Unit
val LocalCarSearchKeys = staticCompositionLocalOf<CarSearchKeys?> { null }
