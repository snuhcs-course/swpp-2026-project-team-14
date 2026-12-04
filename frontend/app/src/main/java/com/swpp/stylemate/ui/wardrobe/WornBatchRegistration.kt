package com.swpp.stylemate.ui.wardrobe

import android.graphics.Bitmap
import android.graphics.Paint
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.swpp.stylemate.data.AccountAccess
import com.swpp.stylemate.data.LocalUserStore
import com.swpp.stylemate.data.recommendation.OutfitRepository
import com.swpp.stylemate.data.wardrobe.WardrobeRepository
import com.swpp.stylemate.ui.components.ScreenScaffold
import com.swpp.stylemate.ui.profile.decodeDownscaled
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.json.JSONObject
import kotlin.math.min

@Composable
fun WornRegistration(account: AccountAccess, onBack: () -> Unit, onBatchSaved: () -> Unit,
                     onAttempt: () -> Unit = {}, onFailure: (String) -> Unit = {}, onRatingPrompt: () -> Unit = {},
                     topBar: (@Composable (() -> Unit, Boolean, Boolean) -> Unit)? = null,
                     providedModel: WornBatchViewModel? = null, onContinueWithSaved: (() -> Unit)? = null) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var reading by remember { mutableStateOf(false) }
    var pendingUris by rememberSaveable { mutableStateOf(arrayListOf<String>()) }
    var pendingCamera by remember { mutableStateOf<Bitmap?>(null) }
    var photoError by remember { mutableStateOf<String?>(null) }
    var confirmation by remember { mutableStateOf<Pair<String, String>?>(null) }
    var editing by rememberSaveable { mutableStateOf<String?>(null) }
    var catalog by remember { mutableStateOf<JSONObject?>(null) }
    var catalogError by remember { mutableStateOf<String?>(null) }
    val store = remember(account.userId) { LocalUserStore.forContext(context, account.userId) }
    val model: WornBatchViewModel = providedModel ?: viewModel(key = "worn-batch-${account.userId}", factory = viewModelFactory {
        initializer { WornBatchViewModel(account, onAttempt, onFailure, onRatingPrompt) }
    })
    val state by model.state.collectAsStateWithLifecycle()
    val photoCount by model.photoCount.collectAsStateWithLifecycle()
    val registrationScroll = rememberScrollState()
    LaunchedEffect(photoError, state.error, catalogError) {
        if (photoError != null || state.error != null || catalogError != null) registrationScroll.animateScrollTo(0)
    }
    var leaving by remember { mutableStateOf(false) }
    fun leave() {
        val saved = model.hasSavedPhotos()
        model.reset()
        if (saved) onBatchSaved() else onBack()
    }
    fun requestLeave() { if (photoCount > 1) leaving = true else leave() }
    val busy = state.busy || reading
    LaunchedEffect(Unit) { onAttempt() }
    LaunchedEffect(photoError) {
        if (photoError != null) onFailure("INVALID_IMAGE")
    }
    LaunchedEffect(Unit) {
        try { catalog = WardrobeRepository.json("/api/wardrobe/options/", store = store, account = account) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { catalogError = "옷 정보 선택지를 불러오지 못했어요. 다시 들어와 주세요." }
    }
    LaunchedEffect(state.busy, state.savedCount) { if (!state.busy && model.allPhotosSaved()) { model.reset(); onBatchSaved() } }
    BackHandler { if (!busy) {
        if (editing != null) editing = null else { requestLeave() }
    } }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(5)) { uris ->
        if (uris.size > 5) photoError = "사진은 최대 5장까지 선택할 수 있어요."
        else if (uris.isNotEmpty()) {
            photoError = null
            model.reset()
            pendingCamera = null
            pendingUris = ArrayList(uris.distinct().map { it.toString() })
        }
    }
    // Camera capture goes to a temporary cache file that is deleted right after it is decoded.
    val captureFile = remember { java.io.File(context.cacheDir, "body_photos/worn-capture.jpg") }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { saved ->
        scope.launch {
            if (saved) {
                reading = true
                photoError = null
                try {
                    val bitmap = decodeDownscaled(context, android.net.Uri.fromFile(captureFile), maxSide = 1536)
                    if (bitmap != null) { model.reset(); pendingUris = arrayListOf(); pendingCamera = bitmap } else photoError = "사진을 읽을 수 없어요. 다시 찍어 주세요."
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { photoError = "사진을 읽을 수 없어요. 다시 찍어 주세요." }
                finally { reading = false }
            }
            kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) { captureFile.delete() }
        }
    }
    fun capture() {
        captureFile.parentFile?.mkdirs()
        try { camera.launch(androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.photos", captureFile)) }
        catch (_: Exception) { captureFile.delete(); photoError = "카메라를 열지 못했어요. 앨범에서 골라 주세요." }
    }
    val cameraPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) capture() else photoError = "카메라 권한을 허용하거나 앨범에서 사진을 골라 주세요."
    }
    fun takePhoto() {
        if (androidx.core.content.ContextCompat.checkSelfPermission(context, android.Manifest.permission.CAMERA) ==
            android.content.pm.PackageManager.PERMISSION_GRANTED) capture()
        else cameraPermission.launch(android.Manifest.permission.CAMERA)
    }
    val pendingCount = pendingUris.size + if (pendingCamera != null) 1 else 0
    fun pickPhotos() {
        if (model.hasPhotoDrafts()) confirmation = "replace" to ""
        else picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
    }
    fun analyzeSelection() {
        pendingCamera?.let { model.detect(it); pendingCamera = null; return }
        val selected = pendingUris.toList()
        if (selected.isNotEmpty()) {
            model.detectPhotos(selected.map { path -> suspend {
                checkNotNull(decodeDownscaled(context, android.net.Uri.parse(path), maxSide = 1536)) { "사진을 읽을 수 없어요. 다른 사진을 골라 주세요." }
            } })
            pendingUris = arrayListOf()
        }
    }
    val photos = model.photos()
    val allItems = photos.filter { it.savedCount == 0 }.flatMap { it.items }
    val selectedCount = photos.filter { it.items.isEmpty() && it.savedCount == 0 }.sumOf { it.selected.size }
    val canContinueWithSaved = onContinueWithSaved != null && !model.hasPhotoDrafts()
    val editorItem = allItems.firstOrNull { it.id == editing }
    if (editorItem != null && catalog != null) {
        WornBatchEditor(editorItem, checkNotNull(catalog), account, onBack = { editing = null }, onEdit = {
            model.focusItem(editorItem.id); model.edit(editorItem.id, it); editing = null
        })
        return
    }
    val reviewing = allItems.isNotEmpty()
    if (reviewing) WornBatchReviewScreen(state.copy(items = allItems, savedCount = 0,
        error = photos.mapNotNull { it.error }.distinct().joinToString("\n").ifBlank { catalogError }),
        catalog, onBack = ::requestLeave, onSave = model::saveAll,
        topBar = topBar?.let { render -> { render(::requestLeave, !busy, true) } },
        onInclude = { id, included -> model.focusItem(id); model.include(id, included) },
        onCrop = { confirmation = "crop" to it }, onRegenerate = { confirmation = "regenerate" to it },
        onRefresh = { model.focusItem(it); model.refresh(it) }, onEdit = { editing = it },
        notice = {
            if (!busy && photos.any { it.items.isEmpty() && it.selected.isNotEmpty() && it.savedCount == 0 })
                TextButton(onClick = { confirmation = "generate" to "" }) { Text("남은 옷 사진 만들기") }
            photos.forEachIndexed { index, photo ->
                if (!busy && photo.error != null && photo.items.isEmpty())
                    TextButton(onClick = { model.retryPhoto(index) }) { Text("사진 ${index + 1} 다시 확인") }
            }
            if (!busy && photos.any { it.savedCount > 0 }) TextButton(onClick = ::requestLeave) { Text("등록 마치기") }
        },
        photo = { label, path, requestId, modifier, scale ->
            ComparisonPhoto(label, path, account, requestId, modifier, contentScale = scale, framed = false)
        })
    else ScreenScaffold(title = "사진으로 등록", onBack = ::requestLeave, navigationEnabled = !busy,
        topBar = topBar?.let { render -> { render(::requestLeave, !busy, false) } },
        primaryLabel = when { pendingCount > 0 -> "선택한 사진 ${pendingCount}장 분석하기"
            selectedCount > 0 -> "선택한 옷 ${selectedCount}벌 사진 만들기"
            canContinueWithSaved -> "등록한 옷으로 계속하기"
            else -> "사진 고르기" },
        primaryEnabled = !busy && ((pendingCount == 0 && selectedCount == 0) || catalog != null),
        onPrimary = { when { pendingCount > 0 -> analyzeSelection()
            selectedCount > 0 -> confirmation = "generate" to ""
            canContinueWithSaved -> onContinueWithSaved?.invoke()
            else -> pickPhotos() } }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(registrationScroll).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)) {
            listOfNotNull(photoError, catalogError).distinct().forEach { com.swpp.stylemate.ui.components.ErrorNotice(it) }
            if (busy) WornBusyOverlay(state.progress.ifBlank { "사진을 가져오고 있어요" })
            Text("옷 사진을 올려주세요", style = MaterialTheme.typography.headlineSmall)
            Text("옷만 찍은 사진도, 입고 있는 사진도 괜찮아요.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            WornPhotoUpload(hasPhoto = pendingCount > 0 || photos.any { it.original != null }, enabled = !busy,
                hasDrafts = model.hasPhotoDrafts(), onPick = {
                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                }, onCamera = ::takePhoto)
            SelectedWornPhotos(pendingUris, pendingCamera, !busy,
                onRemove = { path -> pendingUris = ArrayList(pendingUris.filter { it != path }) },
                onRemoveCamera = { pendingCamera = null }, showExamples = !model.hasPhotoDrafts())
            photos.forEachIndexed { index, photo ->
                if (photo.original != null || photo.error != null) {
                    HorizontalDivider()
                    Text("사진 ${index + 1}", style = MaterialTheme.typography.titleMedium)
                    photo.error?.let { com.swpp.stylemate.ui.components.ErrorNotice(it) }
                    val rows = photo.photo?.optJSONArray("candidates")
                    val candidates = (0 until (rows?.length() ?: 0)).map { rows!!.getJSONObject(it) }
                    photo.original?.let { AutoGarmentCandidates(it, candidates, photo.selected, !busy) { id -> model.selectForPhoto(index, id) } }
                    if (!busy && (photo.error != null || photo.photo?.optString("status") == "detecting"))
                        TextButton(onClick = { model.retryPhoto(index) }) { Text("이 사진 다시 확인") }
                }
            }
            if (selectedCount > 0) Text("선택한 옷마다 이미지를 한 장씩 만들어요. 가려진 부분은 실제 옷과 다를 수 있어요.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
    if (leaving) AlertDialog(onDismissRequest = { leaving = false },
        title = { Text("사진 등록을 마칠까요?") },
        text = { Text("이미 등록한 옷은 유지돼요. 아직 등록하지 않은 사진의 결과는 닫혀요.") },
        confirmButton = { TextButton(onClick = { leaving = false; leave() }) { Text("등록 마치기") } },
        dismissButton = { TextButton(onClick = { leaving = false }) { Text("계속 등록") } })
    confirmation?.let { (action, id) ->
        AlertDialog(onDismissRequest = { confirmation = null },
            title = { Text(when (action) {
                "replace" -> "사진을 새로 선택할까요?"
                "crop" -> "착용 사진으로 등록할까요?"
                else -> "이미지를 생성할까요?"
            }) },
            text = { Text(when (action) {
                "replace" -> "새 사진을 선택하면 기존 사진 전체의 미등록 결과와 편집 내용이 닫혀요. 이미 등록한 옷은 유지돼요."
                "generate" -> "선택한 ${selectedCount}벌의 사진을 만들어요. 옷마다 생성 비용이 발생하며, 완성 후 원본과 비교할 수 있어요."
                "regenerate" -> "이 옷의 사진을 다시 만들어요. 추가 생성 비용이 발생해요."
                "crop" -> "원본의 옷 영역을 저장합니다. 몸이나 다른 옷이 남을 수 있으며 펼친 옷 사진은 아닙니다."
                else -> "아직 저장하지 않은 옷은 옷장에 추가되지 않아요. 이미 사용한 생성 비용은 되돌릴 수 없어요."
            }) },
            confirmButton = { TextButton(onClick = {
                confirmation = null
                when (action) {
                    "replace" -> picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    "generate" -> model.generateAll()
                    "regenerate" -> { model.focusItem(id); model.regenerate(id) }
                    "crop" -> { model.focusItem(id); model.chooseImage(id, "crop") }
                }
            }) { Text(when (action) { "generate", "regenerate" -> "생성하기"; "replace" -> "계속하기"; else -> "확인" }) } },
            dismissButton = { TextButton(onClick = { confirmation = null }) { Text("취소") } })
    }
}

/** Pure selection UI: boxes are automatic proposals, not reconstructed garment images. */
@Composable
internal fun AutoGarmentCandidates(original: Bitmap, candidates: List<JSONObject>, selected: Set<String>,
                                   enabled: Boolean, onToggle: (String) -> Unit) {
    val color = MaterialTheme.colorScheme.primary
    Box(Modifier.fillMaxWidth().height(320.dp)) {
        Image(original.asImageBitmap(), "착용 사진과 자동으로 찾은 옷 영역", Modifier.fillMaxSize(), contentScale = ContentScale.Fit)
        Canvas(Modifier.fillMaxSize()) {
            val scale = min(size.width / original.width, size.height / original.height)
            val width = original.width * scale
            val height = original.height * scale
            val left = (size.width - width) / 2
            val top = (size.height - height) / 2
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color.toArgb(); textSize = 18.dp.toPx(); isFakeBoldText = true }
            candidates.forEachIndexed { index, candidate ->
                if (candidate.getString("id") in selected) {
                    val bounds = candidate.getJSONArray("bounds")
                    val x = left + bounds.getInt(0) * width / 1000
                    val y = top + bounds.getInt(1) * height / 1000
                    drawRect(color, Offset(x, y), Size((bounds.getInt(2) - bounds.getInt(0)) * width / 1000,
                        (bounds.getInt(3) - bounds.getInt(1)) * height / 1000), style = Stroke(2.dp.toPx()))
                    drawContext.canvas.nativeCanvas.drawText("${index + 1}", x + 4.dp.toPx(), y + 20.dp.toPx(), paint)
                }
            }
        }
    }
    candidates.forEachIndexed { index, candidate ->
        val id = candidate.getString("id")
        val bounds = candidate.getJSONArray("bounds")
        val preview = remember(original, id) { cropWornPhoto(original,
            bounds.getInt(0) / 1000f..bounds.getInt(2) / 1000f,
            bounds.getInt(1) / 1000f..bounds.getInt(3) / 1000f) }
        Surface(color = MaterialTheme.colorScheme.surfaceContainer, shape = MaterialTheme.shapes.medium) {
            Row(Modifier.fillMaxWidth().toggleable(id in selected, enabled = enabled, role = Role.Checkbox,
                onValueChange = { onToggle(id) }).padding(12.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Checkbox(id in selected, onCheckedChange = null, enabled = enabled)
                Image(preview.asImageBitmap(), null, Modifier.size(64.dp), contentScale = ContentScale.Fit)
                Text("${index + 1}. ${candidate.getJSONObject("attributes").getString("name")}", Modifier.weight(1f))
            }
        }
    }
}

/** Reuses the existing attribute, color and recommendation-label editor without saving yet. */
@Composable
private fun WornBatchEditor(item: WornBatchItem, catalog: JSONObject, account: AccountAccess,
                             onBack: () -> Unit, onEdit: (JSONObject) -> Unit) {
    val context = LocalContext.current
    val model: GarmentLabelsViewModel = viewModel(key = "worn-batch-labels-${item.id}", factory = viewModelFactory {
        initializer { GarmentLabelsViewModel(OutfitRepository(account)) }
    })
    val labels by model.state.collectAsStateWithLifecycle()
    val options = catalog.optJSONObject("label_options")
    var original by remember(item.id) { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(item.id) {
        try { original = WardrobeRepository.thumbnail(context, "/api/wardrobe/items/${item.id}/worn-image/original/", account) }
        catch (cancelled: CancellationException) { throw cancelled }
        catch (_: Exception) { original = null }
    }
    fun valid(attrs: JSONObject): Boolean {
        val merged = model.merged(attrs.optString("category"), options)
        return GarmentLabels.canSave(labels, item.id, attrs, null, null) && merged != null
    }
    GarmentEditor(item.id, item.payload.getJSONObject("attributes"), null, item.payload.optString("notes"), catalog,
        busy = false, saved = false, error = null, measurementsEnabled = false, saveLabel = "변경 확인",
        estimatedDimensions = matchingWornEstimates(item.record, item.payload.getJSONObject("attributes"),
            model.merged(item.payload.getJSONObject("attributes").optString("category"), options) ?: item.payload.optJSONObject("labels")),
        onBack = { model.reset(); onBack() }, image = original,
        hasLabelChanges = labels.edits.isNotEmpty(),
        photo = { Text("정보는 원본에서 보이는 옷을 기준으로 확인해 주세요. 아직 옷장에 저장하지 않았어요.") },
        canSaveLabels = { attrs, _ -> valid(attrs) },
        labels = { attrs, _ -> GarmentLabelSection(model, item.id, attrs, null, null,
            item.record.optJSONObject("details"), item.payload.optJSONObject("labels"), options, true, manualFit = true) },
        onSave = { payload -> model.merged(payload.getJSONObject("attributes").optString("category"), options)?.let { merged ->
            payload.put("labels", merged)
            payload.getJSONObject("attributes").put("fit_type", JSONObject.NULL).put("leg_shape", JSONObject.NULL)
            onEdit(payload)
            model.reset()
        } })
}

/** Gallery entry styled like the existing body-profile photo slots, with an optional camera button. */
@Composable
internal fun WornPhotoUpload(hasPhoto: Boolean, enabled: Boolean, onCamera: (() -> Unit)? = null,
                            hasDrafts: Boolean = false, onPick: () -> Unit) {
    var pendingSource by remember { mutableStateOf<(() -> Unit)?>(null) }
    fun chooseSource(open: () -> Unit) { if (hasDrafts) pendingSource = open else open() }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(Modifier.fillMaxWidth().clickable(enabled = enabled, role = Role.Button, onClick = { chooseSource(onPick) })
            .semantics { contentDescription = if (hasPhoto) "다른 옷 사진 업로드" else "옷 사진 업로드" },
            shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)) {
            Column(Modifier.fillMaxWidth().heightIn(min = if (hasPhoto) 88.dp else 144.dp).padding(20.dp),
                verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(Icons.Default.Add, null, Modifier.size(32.dp), tint = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
                Text(if (hasPhoto) "다른 사진 고르기" else "옷 사진 고르기", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text("앨범에서 최대 5장 선택", style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        if (onCamera != null) OutlinedButton(onClick = { chooseSource(onCamera) }, enabled = enabled, modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.medium) {
            Text("카메라로 찍기")
        }
    }
    pendingSource?.let { open ->
        AlertDialog(onDismissRequest = { pendingSource = null }, title = { Text("사진을 새로 선택할까요?") },
            text = { Text("새 사진을 선택하면 기존 사진 전체의 미등록 결과와 편집 내용이 닫혀요. 이미 등록한 옷은 유지돼요.") },
            confirmButton = { TextButton(onClick = { pendingSource = null; open() }) { Text("계속하기") } },
            dismissButton = { TextButton(onClick = { pendingSource = null }) { Text("취소") } })
    }
}

@Composable
internal fun SelectedWornPhotos(paths: List<String>, camera: Bitmap?, enabled: Boolean,
    onRemove: (String) -> Unit, onRemoveCamera: () -> Unit, showExamples: Boolean) {
    val context = LocalContext.current
    if (paths.isNotEmpty() || camera != null) {
        Text("선택한 사진 ${paths.size + if (camera != null) 1 else 0}장 · 최대 5장", style = MaterialTheme.typography.titleSmall)
        camera?.let {
            Image(it.asImageBitmap(), "촬영한 옷 사진", Modifier.fillMaxWidth().height(180.dp), contentScale = ContentScale.Fit)
            TextButton(onClick = onRemoveCamera, enabled = enabled) { Text("사진 제외") }
        }
        paths.forEach { path -> key(path) {
            var thumbnail by remember { mutableStateOf<Bitmap?>(null) }
            var failed by remember { mutableStateOf(false) }
            LaunchedEffect(path) {
                try {
                    thumbnail = decodeDownscaled(context, android.net.Uri.parse(path), maxSide = 400)
                    failed = thumbnail == null
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { failed = true }
            }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(140.dp), contentAlignment = Alignment.Center) {
                    thumbnail?.let { Image(it.asImageBitmap(), "선택한 옷 사진", Modifier.fillMaxSize(), contentScale = ContentScale.Fit) }
                    if (failed) Text("사진을 읽지 못했어요", color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = { onRemove(path) }, enabled = enabled) { Text("제외") }
            }
        } }
    } else if (showExamples) {
        Text("이런 사진을 올려주세요", style = MaterialTheme.typography.titleSmall)
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            listOf(com.swpp.stylemate.R.drawable.onboarding_welcome to "옷만 찍은 사진",
                com.swpp.stylemate.R.drawable.onboarding_casual to "입고 있는 사진").forEach { (res, label) ->
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Image(androidx.compose.ui.res.painterResource(res), label, Modifier.fillMaxWidth().height(120.dp), contentScale = ContentScale.Crop)
                    Text(label, style = MaterialTheme.typography.bodySmall)
                }
            }
        }
    }
}
