// AI-generated with Claude Code (Claude Opus 5.5), 2026-10-12, reviewed by Dongkun Moon
package com.swpp.stylemate.ui.home

import androidx.compose.foundation.Image
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.selectable
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.ArrowDropDown
import com.swpp.stylemate.data.recommendation.HomeRegion
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.swpp.stylemate.data.recommendation.Outfit
import com.swpp.stylemate.data.recommendation.OutfitRepository
import com.swpp.stylemate.data.recommendation.OutfitGarment
import com.swpp.stylemate.data.wardrobe.WardrobeRepository
import com.swpp.stylemate.ui.components.OutfitFeedbackButtons
import com.swpp.stylemate.ui.components.PageHeader
import com.swpp.stylemate.ui.wardrobe.OutfitDressed
import com.swpp.stylemate.ui.components.OutfitSaveButton
import com.swpp.stylemate.ui.components.StarRating
import com.swpp.stylemate.ui.components.starsOf
import kotlinx.coroutines.CancellationException
import java.util.Locale

/** Compact outfit comparison. All actions follow the selected outfit; recommendation values stay intact. */
@Composable
fun HomeScreen(
    state: HomeState,
    onRefresh: () -> Unit,
    onLike: () -> Unit,
    onDislike: () -> Unit,
    onSave: () -> Unit,
    onSetupProfile: () -> Unit,
    onOpenWardrobe: () -> Unit,
    onMessageShown: () -> Unit,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit = {},
    onChat: (() -> Unit)? = null,
    fitting: (@Composable (Outfit, Modifier, Boolean) -> Unit)? = null,
    todayPlan: (@Composable () -> Unit)? = null,
    hint: (@Composable () -> Unit)? = null,
    onRegion: ((com.swpp.stylemate.data.recommendation.Region) -> Unit)? = null,
    region: com.swpp.stylemate.data.recommendation.Region? = null,
    placeSearch: (suspend (String) -> List<com.swpp.stylemate.data.recommendation.Region>?)? = null,
    // The weather of any region, for the region sheet's map and list (null in screen tests).
    regionWeather: (suspend (com.swpp.stylemate.data.recommendation.Region) -> com.swpp.stylemate.data.recommendation.Weather?)? = null,
    // null: hang the stored background-free photos; screen tests pass their own renderer.
    photo: (@Composable (OutfitGarment, Modifier) -> Unit)? = null,
    onUnpin: () -> Unit = {},
) {
    val online by com.swpp.stylemate.ui.components.rememberOnline()
    com.swpp.stylemate.ui.components.RetryWhenOnline(waiting = state.error != null) { onRefresh() }
    val snackbar = remember { SnackbarHostState() }
    LaunchedEffect(state.message) {
        state.message?.let { snackbar.showSnackbar(it, duration = if (it.length > 25) SnackbarDuration.Long else SnackbarDuration.Short); onMessageShown() }
    }
    val outfit = state.current
    val pager = rememberPagerState(initialPage = state.index) { state.outfits.size }
    val ready = !state.loading && !state.acting && !pager.isScrollInProgress
    Scaffold(modifier = modifier, containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0), snackbarHost = { SnackbarHost(snackbar) }) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            val boardHeight = (maxHeight * 0.38f).coerceIn(170.dp, 280.dp)
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                PageHeader("오늘의 코디", subtitleContent = { WeatherLine(state, onRegion, Modifier, regionWeather, region, placeSearch) })
                state.pinnedGarment?.let { garment ->
                    PinnedGarmentCard(garment, onUnpin, enabled = !state.acting)
                }
                todayPlan?.let { content -> Box(Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp)) { content() } }
                hint?.let { content -> Box(Modifier.padding(horizontal = 20.dp).padding(bottom = 12.dp)) { content() } }
                when {
                    state.errorCode == HomeState.NO_PROFILE -> EmptyState("체형 정보가 필요해요",
                        "체형 분석을 하면 내 몸에 맞는 옷으로 코디를 골라 드려요.", "체형 분석하기", onSetupProfile)
                    state.errorCode == "WARDROBE_TOO_SMALL" -> EmptyState("옷을 조금 더 등록해 주세요",
                        state.error.orEmpty(), "옷장으로 가기", onOpenWardrobe)
                    outfit == null && state.loading -> Box(Modifier.fillMaxWidth().height(boardHeight), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    outfit == null && com.swpp.stylemate.ui.components.isConnectionProblem(state.error ?: OutfitRepository.SERVER_ERROR, online) ->
                        com.swpp.stylemate.ui.components.ConnectionErrorState(online, onRefresh, retrying = state.loading,
                            message = state.error)
                    outfit == null -> EmptyState("코디를 불러오지 못했어요", state.error ?: OutfitRepository.SERVER_ERROR,
                        "다시 시도", onRefresh)
                    else -> {
                        state.error?.let { error ->
                            if (com.swpp.stylemate.ui.components.isConnectionProblem(error, online)) {
                                com.swpp.stylemate.ui.components.ConnectionBanner(online, onRefresh,
                                    Modifier.padding(horizontal = 20.dp).padding(bottom = 8.dp), enabled = ready)
                            } else Column(Modifier.padding(horizontal = 20.dp)) {
                                Text(error, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
                                TextButton(onClick = onRefresh, enabled = ready) { Text("다시 시도") }
                            }
                        }
                        OutfitCarousel(state, pager, boardHeight, onSelect, photo)
                        Column(Modifier.padding(horizontal = 20.dp)) {
                            outfit.score?.let { score ->
                                Row(Modifier.fillMaxWidth().padding(vertical = 8.dp), horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically) {
                                    Text("추천 별점", style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Spacer(Modifier.width(8.dp))
                                    StarRating(starsOf(score), size = 18.dp)
                                }
                            }
                            Row(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                fitting?.invoke(outfit, Modifier.weight(1f), ready)
                                onChat?.let { chat ->
                                    Button(onClick = chat, enabled = ready, shape = MaterialTheme.shapes.medium,
                                        contentPadding = PaddingValues(horizontal = 8.dp),
                                        modifier = Modifier.weight(1f).heightIn(min = 52.dp)) { Text("대화로 수정하기") }
                                }
                            }
                            OutfitFeedbackButtons(outfit.feedback, ready, onLike, onDislike,
                                Modifier.padding(top = 10.dp), leading = { m ->
                                    OutfitSaveButton(outfit.saved, ready, onSave, m)
                                })
                            OutfitInformation(outfit, state.notes)
                            OutlinedButton(onClick = onRefresh, enabled = ready, shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth().padding(top = 16.dp).heightIn(min = 48.dp)) {
                                Icon(Icons.Filled.Refresh, null, Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("새로 추천")
                            }
                        }
                    }
                }
                Spacer(Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun PinnedGarmentCard(garment: PinnedGarment, onUnpin: () -> Unit, enabled: Boolean) {
    val ink = MaterialTheme.colorScheme.primary
    Surface(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 12.dp),
        shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.secondaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
        Row(Modifier.padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            Canvas(Modifier.size(20.dp)) {
                drawPath(Path().apply {
                    moveTo(size.width * .28f, size.height * .08f)
                    lineTo(size.width * .72f, size.height * .08f)
                    lineTo(size.width * .72f, size.height * .22f)
                    lineTo(size.width * .63f, size.height * .22f)
                    lineTo(size.width * .63f, size.height * .48f)
                    lineTo(size.width * .80f, size.height * .68f)
                    lineTo(size.width * .20f, size.height * .68f)
                    lineTo(size.width * .37f, size.height * .48f)
                    lineTo(size.width * .37f, size.height * .22f)
                    lineTo(size.width * .28f, size.height * .22f)
                    close()
                }, ink)
                drawLine(ink, Offset(size.width * .5f, size.height * .65f),
                    Offset(size.width * .5f, size.height * .95f), strokeWidth = 1.5.dp.toPx())
            }
            Column(Modifier.weight(1f)) {
                Text("고정한 옷", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(garment.name, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            }
            TextButton(onClick = onUnpin, enabled = enabled) { Text("고정 해제") }
        }
    }
}

/** Selecting a cached outfit does not request new recommendations. */
@Composable
private fun OutfitCarousel(state: HomeState, pager: PagerState, height: Dp, onSelect: (Int) -> Unit,
    photo: (@Composable (OutfitGarment, Modifier) -> Unit)?) {
    val selectedIndex by rememberUpdatedState(state.index)
    val select by rememberUpdatedState(onSelect)
    LaunchedEffect(pager) {
        // Tab restoration or an empty state can leave the pager at an older selection.
        pager.scrollToPage(selectedIndex)
        snapshotFlow { pager.settledPage }.collect { if (it != selectedIndex) select(it) }
    }
    LaunchedEffect(state.index) {
        if (pager.currentPage != state.index) pager.animateScrollToPage(state.index)
    }
    HorizontalPager(pager, Modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = if (state.outfits.size > 1) 28.dp else 20.dp),
        pageSpacing = 12.dp, userScrollEnabled = !state.loading && !state.acting,
        key = { state.outfits[it].id }) { page ->
        Box(Modifier.fillMaxWidth().height(height).semantics {
            contentDescription = "코디 ${page + 1} / ${state.outfits.size}"
        }) {
            OutfitDressed(state.outfits[page].items, photo = photo)
            com.swpp.stylemate.ui.wardrobe.SpreadTip(state.outfits[page].id, active = page == state.index && !state.loading, screen = "home",
                Modifier.align(Alignment.BottomCenter))
            if (state.loading) CircularProgressIndicator(Modifier.align(Alignment.Center))
        }
    }
    if (state.outfits.size > 1) Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically) {
        repeat(state.outfits.size) { page ->
            IconButton(onClick = { onSelect(page) }, enabled = !state.loading && !state.acting && !pager.isScrollInProgress,
                modifier = Modifier.size(40.dp).semantics {
                    contentDescription = "코디 ${page + 1} 선택"
                    selected = state.index == page
                }) {
                Box(Modifier.width(if (state.index == page) 20.dp else 6.dp).height(6.dp).clip(CircleShape)
                    .background(if (state.index == page) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant))
            }
        }
    }
}

@Composable
private fun OutfitInformation(outfit: Outfit, notes: List<String>) {
    val reasons = outfit.reasons.filter { it.text.isNotBlank() }.distinctBy { it.text.trim() }
    Column(Modifier.fillMaxWidth().padding(top = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (reasons.isNotEmpty()) {
            Text("이 코디를 고른 이유", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            reasons.forEachIndexed { index, reason ->
                if (index > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.Top) {
                    val label = when (reason.kind) { "color" -> "색상"; "body", "fit" -> "체형"; "season", "weather" -> "날씨"; "style" -> "취향"; else -> "조합" }
                    Text(label, Modifier.widthIn(min = 40.dp), style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(reason.text.trim(), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
        notes.forEach { Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

@Composable
private fun WeatherLine(state: HomeState, onRegion: ((com.swpp.stylemate.data.recommendation.Region) -> Unit)?, modifier: Modifier,
                        regionWeather: (suspend (com.swpp.stylemate.data.recommendation.Region) -> com.swpp.stylemate.data.recommendation.Weather?)? = null,
                        region: com.swpp.stylemate.data.recommendation.Region? = null,
                        placeSearch: (suspend (String) -> List<com.swpp.stylemate.data.recommendation.Region>?)? = null) {
    var picking by rememberSaveable { mutableStateOf(false) }
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        val region = Modifier.clip(MaterialTheme.shapes.medium).then(
            if (onRegion != null) Modifier.clickable(onClickLabel = "날씨 지역 바꾸기") { picking = true } else Modifier)
        Row(region.padding(end = 2.dp, top = 2.dp, bottom = 2.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Filled.LocationOn, contentDescription = null, Modifier.size(16.dp), tint = MaterialTheme.colorScheme.primary)
            Text(state.region, Modifier.padding(start = 2.dp), style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
            if (onRegion != null) Icon(Icons.Filled.ArrowDropDown, contentDescription = null, Modifier.size(18.dp), tint = muted)
        }
        val rest = weatherLine(state)
        if (rest.isNotBlank()) Text(" · $rest", style = MaterialTheme.typography.bodyMedium, color = muted,
            maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
    if (picking && onRegion != null) {
        val here = region ?: HomeRegion.of(state.region) ?: HomeRegion.SEOUL
        RegionSheet(here, state.weather, load = { regionWeather?.invoke(it) }, search = { placeSearch?.invoke(it) },
            onPick = { picking = false; if (it.key != here.key) onRegion(it) }, onDismiss = { picking = false })
    }
}

private fun weatherLine(state: HomeState): String {
    val w = state.weather ?: return when {
        state.outfits.isNotEmpty() -> "날씨 정보 없이 18°C 기준으로 골랐어요"
        state.loading -> "날씨를 확인하고 있어요"
        else -> "" // no profile or an error: the card below explains
    }
    val parts = listOf("${String.format(Locale.KOREA, "%.0f", w.temp)}°C", w.label,
        if (kotlin.math.abs(w.apparent - w.temp) >= 2) "체감 ${String.format(Locale.KOREA, "%.0f", w.apparent)}°C" else null, w.band)
    return parts.filterNotNull().filter { it.isNotBlank() }.joinToString(" · ")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EmptyState(title: String, text: String, action: String, onAction: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 28.dp, vertical = 48.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
        Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        Button(onClick = onAction, shape = MaterialTheme.shapes.medium) { Text(action) }
    }
}

/** Loads a wardrobe photo while its card is visible. */
@Composable
fun GarmentThumbnail(path: String, name: String, modifier: Modifier = Modifier) {
    val context = androidx.compose.ui.platform.LocalContext.current.applicationContext
    val account = com.swpp.stylemate.ui.LocalAccountAccess.current
    var bitmap by remember(path) { mutableStateOf<ImageBitmap?>(null) }
    var failed by remember(path) { mutableStateOf(false) }
    LaunchedEffect(path) {
        if (bitmap != null) return@LaunchedEffect
        try {
            bitmap = WardrobeRepository.thumbnail(context, path, account)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
        }
        failed = failed || bitmap == null
    }
    Surface(modifier, color = MaterialTheme.colorScheme.surfaceContainer) {
        Box(contentAlignment = Alignment.Center) {
            bitmap?.let { Image(it, name, Modifier.fillMaxSize().padding(8.dp), contentScale = ContentScale.Fit) }
                ?: if (failed) Text(name, style = MaterialTheme.typography.labelMedium, textAlign = TextAlign.Center)
                   else CircularProgressIndicator(Modifier.size(24.dp))
        }
    }
}
