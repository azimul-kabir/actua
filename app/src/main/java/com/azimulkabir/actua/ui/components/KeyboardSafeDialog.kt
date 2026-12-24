package com.azimulkabir.actua.ui.components

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.core.view.WindowCompat
import com.azimulkabir.actua.ui.theme.Spacing

/**
 * For a tall dialog with a text field. The platform's dialog window does not shrink for the keyboard, which
 * then covers the buttons. Pass both to the dialog: the window draws edge to edge and the modifier keeps the
 * content clear of the keyboard and system bars, so the scrolling body gives up the height instead.
 */
internal val KeyboardSafeDialogProperties = DialogProperties(decorFitsSystemWindows = false)

internal fun Modifier.keyboardSafeDialog(): Modifier = safeDrawingPadding().padding(vertical = Spacing.md)

/** For a dialog that fills the screen edge to edge: system bar icons that show on the page behind them. */
@Composable
internal fun FullScreenDialogSystemBars() {
    val view = LocalView.current
    val light = MaterialTheme.colorScheme.background.luminance() > 0.5f
    SideEffect {
        val window = (view.parent as? DialogWindowProvider)?.window ?: return@SideEffect
        WindowCompat.getInsetsController(window, view).apply {
            isAppearanceLightStatusBars = light
            isAppearanceLightNavigationBars = light
        }
    }
}
