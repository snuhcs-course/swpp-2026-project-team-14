// AI-generated with Claude Code (Claude Opus 5.5), 2026-12-01, reviewed by Dongkun Moon
package com.swpp.stylemate.ui.components

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.swpp.stylemate.data.recommendation.ErrorMessages
import com.swpp.stylemate.ui.theme.StyleMateTheme

/**
 * Whether the phone has a working internet connection, updated as it changes (issue #133).
 * Previews and tests without a ConnectivityManager count as online.
 */
@Composable
fun rememberOnline(): State<Boolean> {
    val context = LocalContext.current.applicationContext
    val manager = remember(context) { context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager }
    val online = remember(manager) { mutableStateOf(manager?.let(::hasInternet) ?: true) }
    if (manager == null || LocalInspectionMode.current) return online
    DisposableEffect(manager) {
        var currentNetwork = manager.activeNetwork
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { currentNetwork = network }
            override fun onLost(network: Network) {
                if (network == currentNetwork) { currentNetwork = null; online.value = false }
            }
            override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
                if (network == currentNetwork) online.value = hasValidatedInternet(capabilities)
            }
        }
        val registered = runCatching { manager.registerDefaultNetworkCallback(callback) }.isSuccess
        onDispose { if (registered) runCatching { manager.unregisterNetworkCallback(callback) } }
    }
    return online
}

private fun hasInternet(manager: ConnectivityManager): Boolean = runCatching {
    hasValidatedInternet(manager.getNetworkCapabilities(manager.activeNetwork))
}.getOrDefault(true)

internal fun hasValidatedInternet(capabilities: NetworkCapabilities?): Boolean =
    capabilities?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
        capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

/** Messages that mean the server could not be reached, as opposed to a refusal of the request itself. */
fun isConnectionProblem(message: String?, online: Boolean): Boolean = message != null && (!online ||
    message in setOf(ErrorMessages.NETWORK, ErrorMessages.TIMEOUT, ErrorMessages.BUSY, ErrorMessages.UNAVAILABLE,
        ErrorMessages.SERVER) || "연결하지 못했어요" in message || "연결을 확인" in message)

private val INFORMATIVE = setOf(ErrorMessages.TIMEOUT, ErrorMessages.BUSY, ErrorMessages.UNAVAILABLE)

/** Calls [onRetry] once when the connection comes back while [waiting]: no button press needed. */
@Composable
fun RetryWhenOnline(waiting: Boolean, online: Boolean, onRetry: () -> Unit) {
    val retry by rememberUpdatedState(onRetry)
    val wasOffline = remember { mutableStateOf(!online) }
    LaunchedEffect(online, waiting) {
        val reconnected = wasOffline.value && online
        wasOffline.value = !online
        if (reconnected && waiting) retry()
    }
}

/**
 * Full state when a screen has nothing to show because the server could not be reached: a line drawing,
 * a title that says whether the phone is offline or the server is, what happens next, and a retry.
 */
@Composable
fun ConnectionErrorState(
    online: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    retrying: Boolean = false,
    message: String? = null,
) {
    Column(modifier.fillMaxWidth().padding(horizontal = 32.dp, vertical = 40.dp).testTag("connection-error")
        .semantics(mergeDescendants = false) { liveRegion = LiveRegionMode.Polite },
        horizontalAlignment = Alignment.CenterHorizontally) {
        ConnectionIllustration(online, Modifier.size(96.dp))
        Spacer(Modifier.height(20.dp))
        Text(if (online) "서버와 잠시 연결이 끊겼어요" else "인터넷에 연결되어 있지 않아요",
            style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Spacer(Modifier.height(8.dp))
        // Only messages that add something (a slow or busy server) replace the default lines; a generic
        // "could not connect" would just repeat the title.
        Text(if (online) message?.takeIf { it in INFORMATIVE } ?: "잠시 후 다시 시도해 주세요.\n내 옷장과 저장한 코디는 그대로 있어요."
            else "와이파이나 모바일 데이터를 켜 주세요.\n연결되면 자동으로 다시 불러올게요.",
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center)
        Spacer(Modifier.height(24.dp))
        Button(onClick = onRetry, enabled = !retrying, shape = MaterialTheme.shapes.medium,
            modifier = Modifier.heightIn(min = 48.dp)) {
            if (retrying) {
                CircularProgressIndicator(Modifier.size(16.dp), color = MaterialTheme.colorScheme.onPrimary, strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
            }
            Text(if (retrying) "다시 연결하는 중" else "다시 시도")
        }
    }
}

/** Slim notice above content that is still shown from before, when refreshing it failed. */
@Composable
fun ConnectionBanner(online: Boolean, onRetry: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.background,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier.fillMaxWidth().testTag("connection-banner")) {
        Row(Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            ConnectionIllustration(online, Modifier.size(22.dp), thin = true)
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(if (online) "서버에 연결하지 못했어요" else "오프라인이에요", style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold)
                Text(if (online) "이전에 불러온 내용을 보여주고 있어요." else "연결되면 자동으로 새로 불러올게요.",
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = onRetry, enabled = enabled, modifier = Modifier.heightIn(min = 48.dp)) { Text("다시 시도") }
        }
    }
}

/** Wi-Fi arcs crossed out when offline; a cloud with a broken link when the server is down. */
@Composable
private fun ConnectionIllustration(online: Boolean, modifier: Modifier, thin: Boolean = false) {
    val ink = MaterialTheme.colorScheme.onSurface
    val muted = MaterialTheme.colorScheme.outline
    Canvas(modifier) {
        val w = size.width
        val stroke = Stroke((if (thin) 1.6.dp else 2.5.dp).toPx(), cap = StrokeCap.Round)
        if (!online) {
            val center = Offset(w / 2, w * .78f)
            listOf(.62f, .42f, .22f).forEachIndexed { index, r ->
                drawArc(if (index == 0) muted else ink, 215f, 110f, false,
                    Offset(center.x - w * r, center.y - w * r), Size(w * r * 2, w * r * 2), style = stroke)
            }
            drawCircle(ink, w * .05f, center)
            drawLine(ink, Offset(w * .18f, w * .14f), Offset(w * .84f, w * .86f), stroke.width, StrokeCap.Round)
        } else {
            // cloud outline
            drawArc(ink, 160f, 220f, false, Offset(w * .14f, w * .30f), Size(w * .34f, w * .34f), style = stroke)
            drawArc(ink, 200f, 160f, false, Offset(w * .34f, w * .16f), Size(w * .42f, w * .42f), style = stroke)
            drawArc(ink, 250f, 190f, false, Offset(w * .60f, w * .32f), Size(w * .28f, w * .30f), style = stroke)
            drawLine(ink, Offset(w * .25f, w * .62f), Offset(w * .78f, w * .62f), stroke.width, StrokeCap.Round)
            // broken link below the cloud
            drawLine(ink, Offset(w * .5f, w * .70f), Offset(w * .5f, w * .76f), stroke.width, StrokeCap.Round)
            drawLine(muted, Offset(w * .5f, w * .84f), Offset(w * .5f, w * .90f), stroke.width, StrokeCap.Round)
            drawLine(muted, Offset(w * .40f, w * .80f), Offset(w * .46f, w * .80f), stroke.width, StrokeCap.Round)
            drawLine(muted, Offset(w * .54f, w * .80f), Offset(w * .60f, w * .80f), stroke.width, StrokeCap.Round)
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun ConnectionPreview() {
    StyleMateTheme {
        Column {
            ConnectionErrorState(online = false, onRetry = {})
            ConnectionBanner(online = true, onRetry = {}, modifier = Modifier.padding(16.dp))
        }
    }
}

