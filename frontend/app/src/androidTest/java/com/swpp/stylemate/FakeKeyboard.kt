package com.swpp.stylemate

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat

/**
 * Lays [content] out as if a full-height on-screen keyboard were [shown]. With a hardware keyboard, which
 * emulators report, Gboard only shows a small floating bar, so the real one cannot be relied on in a test.
 */
@Composable
internal fun WithKeyboard(shown: Boolean, content: @Composable () -> Unit) {
    val height = with(LocalDensity.current) { 320.dp.roundToPx() }
    val insets = WindowInsetsCompat.Builder()
        .setInsets(WindowInsetsCompat.Type.ime(), Insets.of(0, 0, 0, if (shown) height else 0))
        .setVisible(WindowInsetsCompat.Type.ime(), shown)
        .build()
    DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets), content)
}
