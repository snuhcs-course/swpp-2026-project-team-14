package com.swpp.stylemate.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/** Persistent, accessible error guidance. The caller owns recovery and loading state. */
@Composable
fun ErrorNotice(message: String, modifier: Modifier = Modifier,
    onRetry: (() -> Unit)? = null, retryEnabled: Boolean = true,
    retryLabel: String = "다시 시도") {
    Surface(modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(message, style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.error)
            if (onRetry != null) TextButton(onClick = onRetry, enabled = retryEnabled,
                modifier = Modifier.heightIn(min = 48.dp)) { Text(retryLabel) }
        }
    }
}
