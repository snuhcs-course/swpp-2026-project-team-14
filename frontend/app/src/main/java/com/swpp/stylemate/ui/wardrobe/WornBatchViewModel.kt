package com.swpp.stylemate.ui.wardrobe

import android.graphics.Bitmap
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.swpp.stylemate.data.AccountAccess
import com.swpp.stylemate.data.wardrobe.WornGenerationRepository
import com.swpp.stylemate.data.wardrobe.WornPhotoRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.util.UUID

data class WornBatchItem(val record: JSONObject, val generation: JSONObject, val payload: JSONObject,
    val requestId: String = UUID.randomUUID().toString(), val included: Boolean = true,
    val imageChoice: String? = null, val error: String? = null) {
    val id: String get() = record.getString("id")
}

data class WornBatchState(val original: Bitmap? = null, val photo: JSONObject? = null,
    val selected: Set<String> = emptySet(), val items: List<WornBatchItem> = emptyList(),
    val busy: Boolean = false, val progress: String = "", val error: String? = null, val savedCount: Int = 0)

internal fun canSaveWornBatch(items: List<WornBatchItem>): Boolean {
    val chosen = items.filter { it.included }
    return chosen.isNotEmpty() && chosen.all { item ->
        item.imageChoice in setOf("generated", "crop") &&
            (item.imageChoice != "generated" || item.generation.optString("status") == "ready") &&
            item.generation.optString("status") != "running" &&
            item.payload.getJSONObject("attributes").optString("name").isNotBlank()
    }
}

internal fun wornBatchSaveProblem(items: List<WornBatchItem>): String? {
    val selected = items.filter { it.included }
    return when {
        selected.isEmpty() -> "등록할 옷을 하나 이상 선택해 주세요."
        selected.any { it.generation.optString("status") == "running" } -> "선택한 옷의 사진을 만들고 있어요. 완료되면 등록할 수 있어요."
        selected.any { it.imageChoice == null } -> "사진을 만들지 못한 옷이 있어요. 다시 만들거나, 착용 사진을 사용하거나, 선택에서 빼 주세요."
        selected.any { it.payload.getJSONObject("attributes").optString("name").isBlank() } -> "정보 수정에서 비어 있는 옷 이름을 입력해 주세요."
        else -> null
    }
}

internal fun detectionErrorMessage(code: String): String = when (code) {
    "IMAGE_MULTIPLE_PEOPLE" -> "한 사람만 나온 사진을 골라 주세요."
    "IMAGE_NO_PERSON" -> "등록할 옷이 잘 보이는 사진으로 다시 선택해 주세요. 옷만 찍은 사진도 사용할 수 있어요."
    "IMAGE_TARGET_UNCLEAR" -> "등록할 옷을 구분하지 못했어요. 옷이 더 잘 보이는 다른 사진을 골라 주세요."
    "AI_RATE_LIMITED", "AI_BUSY" -> "분석 요청이 많습니다. 잠시 후 다른 사진으로 다시 시도해 주세요."
    "AI_CREDITS_REQUIRED" -> "옷 분석 서비스의 잔액이 부족해요. 관리자에게 충전을 요청해 주세요."
    "AI_TIMEOUT", "DETECTION_INTERRUPTED" -> "옷 찾기가 시간 안에 끝나지 않았어요. 사진을 다시 선택해 주세요."
    "AI_NOT_CONFIGURED", "AI_AUTH_FAILED", "AI_MODEL_UNAVAILABLE" -> "서버의 옷 분석 API 설정을 확인해 주세요."
    "AI_REQUEST_INVALID" -> "서버 오류로 사진을 분석하지 못했어요. 잠시 후 다시 시도해 주세요."
    "AI_INVALID_RESPONSE" -> "분석 결과를 읽지 못했어요. 잠시 후 사진을 다시 선택해 주세요."
    "AI_PROVIDER_ERROR", "AI_UNAVAILABLE" -> "옷 분석 서비스에 연결하지 못했어요. 잠시 후 다시 시도해 주세요."
    else -> "옷 분석을 완료하지 못했어요. 잠시 후 다시 시도해 주세요."
}

class WornBatchViewModel internal constructor(
    private val uploadPhoto: suspend (ByteArray, String) -> JSONObject,
    private val requestPhoto: suspend (String, String, JSONObject?) -> JSONObject,
    private val requestGeneration: suspend (String, String, JSONObject?) -> JSONObject,
    private val onAttempt: () -> Unit = {},
    private val onFailure: (String) -> Unit = {},
    private val onRatingPrompt: () -> Unit = {},
) : ViewModel() {
    constructor(account: AccountAccess, onAttempt: () -> Unit = {}, onFailure: (String) -> Unit = {},
                onRatingPrompt: () -> Unit = {}) : this(
        { bytes, id -> WornPhotoRepository.upload(account, bytes, id) },
        { id, action, body -> WornPhotoRepository.request(account, id, action, body) },
        { id, action, body -> WornGenerationRepository.request(account, id, action, body) },
        onAttempt, onFailure, onRatingPrompt,
    )
    private val mutable = MutableStateFlow(WornBatchState())
    val state = mutable.asStateFlow()
    private var uploadId = UUID.randomUUID().toString()
    private var upload: ByteArray? = null
    private var job: Job? = null
    private var savedDuringRegistration = false

    private data class PhotoDraft(val state: WornBatchState, val bytes: ByteArray?, val operationId: String)
    private val drafts = mutableListOf<PhotoDraft>()
    private var photoLoaders = emptyList<suspend () -> Pair<Bitmap?, ByteArray>>()
    private val mutablePhotoIndex = MutableStateFlow(0)
    val photoIndex = mutablePhotoIndex.asStateFlow()
    private val mutablePhotoCount = MutableStateFlow(0)
    val photoCount = mutablePhotoCount.asStateFlow()

    fun selectPhoto(index: Int) {
        if (mutable.value.busy || index !in drafts.indices) return
        drafts[mutablePhotoIndex.value] = PhotoDraft(mutable.value, upload, uploadId)
        activatePhoto(index)
    }

    private fun activatePhoto(index: Int) {
        val draft = drafts[index]
        mutablePhotoIndex.value = index
        upload = draft.bytes
        uploadId = draft.operationId
        mutable.value = draft.state.copy(busy = false)
    }

    fun photoStatus(index: Int): String {
        val value = if (index == mutablePhotoIndex.value) mutable.value else drafts.getOrNull(index)?.state
        return when {
            value == null -> "대기"
            value.savedCount > 0 -> "등록 완료"
            value.error != null -> "확인 필요"
            value.busy -> "처리 중"
            else -> "결과 확인"
        }
    }

    fun hasSavedPhotos() = savedDuringRegistration || mutable.value.savedCount > 0 || drafts.any { it.state.savedCount > 0 }

    fun hasPhotoDrafts() = mutablePhotoCount.value > 0 || mutable.value.original != null ||
        mutable.value.photo != null || mutable.value.items.isNotEmpty()

    fun allPhotosSaved(): Boolean = hasSavedPhotos() && photos().all {
        it.savedCount > 0 || (it.error == null &&
            if (it.items.isNotEmpty()) it.items.none { item -> item.included } else it.selected.isEmpty())
    }

    /** Decode and analyze sequentially; failed photos keep their own retry operation. */
    fun detectPhotos(loaders: List<suspend () -> Bitmap>) = detectSources(loaders.map { load -> suspend {
        val bitmap = load()
        bitmap to withContext(Dispatchers.IO) { ByteArrayOutputStream().also {
            check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it))
        }.toByteArray() }
    } })

    internal fun detectSources(loaders: List<suspend () -> Pair<Bitmap?, ByteArray>>) {
        if (mutable.value.busy) return
        require(loaders.size in 1..5)
        photoLoaders = loaders
        drafts.clear()
        mutablePhotoIndex.value = 0
        mutablePhotoCount.value = loaders.size
        mutable.value = WornBatchState()
        run {
            for ((index, load) in loaders.withIndex()) {
                uploadId = UUID.randomUUID().toString()
                upload = null
                mutable.value = WornBatchState(busy = true, progress = "사진 분석 중 · ${index + 1}/${loaders.size}")
                try {
                    val (bitmap, bytes) = load()
                    currentCoroutineContext().ensureActive()
                    mutable.value = mutable.value.copy(original = bitmap)
                    upload = bytes
                    uploadAndPoll()
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) {
                    currentCoroutineContext().ensureActive()
                    if (error is com.swpp.stylemate.data.AuthException) throw error
                    onFailure(com.swpp.stylemate.data.usage.usageErrorCode(error))
                    mutable.value = mutable.value.copy(error = error.message ?: "사진을 읽지 못했어요.")
                }
                drafts.add(PhotoDraft(mutable.value.copy(busy = false), upload, uploadId))
            }
            activatePhoto(0)
        }
    }

    private fun run(action: suspend () -> Unit) {
        if (mutable.value.busy) return
        onAttempt()
        mutable.value = mutable.value.copy(busy = true, error = null)
        job = viewModelScope.launch {
            try { action() }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) {
                currentCoroutineContext().ensureActive()
                onFailure(com.swpp.stylemate.data.usage.usageErrorCode(error))
                mutable.value = mutable.value.copy(error = error.message ?: "요청을 처리하지 못했어요.")
            }
            finally {
                if (currentCoroutineContext().isActive) mutable.value = mutable.value.copy(busy = false)
            }
        }
    }

    fun detect(bitmap: Bitmap) {
        detect(bitmap) {
            withContext(Dispatchers.IO) { ByteArrayOutputStream().also {
                check(bitmap.compress(Bitmap.CompressFormat.JPEG, 90, it))
            }.toByteArray() }
        }
    }

    internal fun detect(original: Bitmap? = null, encode: suspend () -> ByteArray) {
        if (mutable.value.busy) return
        drafts.clear()
        photoLoaders = emptyList()
        mutablePhotoIndex.value = 0
        mutablePhotoCount.value = 0
        uploadId = UUID.randomUUID().toString()
        upload = null
        mutable.value = WornBatchState(original = original)
        run {
            mutable.value = mutable.value.copy(progress = "사진 속 옷을 찾고 있어요")
            upload = encode()
            uploadAndPoll()
        }
    }

    fun retrySelectedPhoto() = run {
        if (upload == null || mutable.value.photo?.optString("status") == "failed") {
            val loaded = photoLoaders.getOrNull(mutablePhotoIndex.value)?.invoke()
            if (loaded != null) {
                upload = loaded.second
                mutable.value = mutable.value.copy(original = loaded.first, photo = null)
            } else checkNotNull(upload)
            uploadId = UUID.randomUUID().toString()

        }
        uploadAndPoll()
    }

    /** Reuse the same operation ID after a lost response; never reanalyze automatically. */
    fun refreshPhoto() = run {
        if (mutable.value.photo == null) uploadAndPoll()
        else {
            val result = requestPhoto(mutable.value.photo!!.getString("id"), "", null)
            acceptPhoto(result)
        }
    }

    private suspend fun uploadAndPoll() {
        var result = uploadPhoto(checkNotNull(upload), uploadId)
        currentCoroutineContext().ensureActive()
        acceptPhoto(result)
        repeat(35) {
            if (result.optString("status") != "detecting") return
            delay(1200)
            result = requestPhoto(result.getString("id"), "", null)
            currentCoroutineContext().ensureActive()
            acceptPhoto(result)
        }
    }

    private fun acceptPhoto(result: JSONObject) {
        if (result.optString("status") == "failed") onFailure(result.optString("error").ifBlank { "WORN_REGISTRATION_FAILED" })
        val candidates = result.optJSONArray("candidates") ?: JSONArray()
        mutable.value = mutable.value.copy(photo = result,
            selected = (0 until candidates.length()).map { candidates.getJSONObject(it).getString("id") }.toSet(),
            error = if (result.optString("status") == "failed") detectionErrorMessage(result.optString("error")) else null)
    }

    fun select(id: String) {
        if (!mutable.value.busy && mutable.value.items.isEmpty()) mutable.value = mutable.value.copy(
            selected = mutable.value.selected.let { if (id in it) it - id else it + id })
    }

    fun generateSelected() = run { generateCurrent() }

    private suspend fun generateCurrent() {
        val state = mutable.value
        check(state.selected.isNotEmpty())
        mutable.value = state.copy(busy = true, progress = "선택한 옷을 준비하고 있어요", error = null)
        val result = requestPhoto(state.photo!!.getString("id"), "prepare",
            JSONObject().put("candidate_ids", JSONArray(state.selected.toList())))
        currentCoroutineContext().ensureActive()
        val records = result.getJSONArray("items")
        mutable.value = mutable.value.copy(items = (0 until records.length()).map { index ->
            val record = records.getJSONObject(index)
            val generation = record.getJSONObject("generation")
            WornBatchItem(record, generation, JSONObject()
                .put("attributes", JSONObject(record.getJSONObject("attributes").toString()))
                .put("dimensions", JSONObject.NULL).put("notes", record.optString("notes"))
                .put("labels", JSONObject(record.getJSONObject("labels").toString())),
                imageChoice = if (generation.optString("status") == "ready") "generated" else null)
        })
        // Each selected garment is a separate paid call. Never regenerate a completed draft.
        for ((index, item) in mutable.value.items.withIndex()) {
            mutable.value = mutable.value.copy(progress = "옷장에 담기 좋게 가지런히 펴고 있어요 · ${index + 1}/${records.length()}")
            if (item.generation.optString("status") == "pending") {
                try { generateOne(item.id, item.requestId) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) {
                    onFailure(com.swpp.stylemate.data.usage.usageErrorCode(error))
                    update(item.id) { it.copy(error = error.message) }
                    break // An ambiguous network failure must be checked, not automatically retried.
                }
                val code = mutable.value.items.first { it.id == item.id }.generation.optString("error")
                if (code in setOf("GENERATION_RATE_LIMITED", "GENERATION_CREDITS_REQUIRED", "GENERATION_AUTH_FAILED", "GENERATION_NOT_CONFIGURED")) break
            }
        }
    }

    private fun update(id: String, action: (WornBatchItem) -> WornBatchItem) {
        mutable.value = mutable.value.copy(items = mutable.value.items.map { if (it.id == id) action(it) else it })
    }

    private suspend fun generateOne(id: String, requestId: String) {
        update(id) { it.copy(imageChoice = null, error = null, requestId = requestId) }
        var result = requestGeneration(id, "generation", JSONObject().put("request_id", requestId))
        currentCoroutineContext().ensureActive()
        update(id) { it.copy(generation = result, imageChoice = if (result.optString("status") == "ready") "generated" else null) }
        repeat(40) {
            if (result.optString("status") != "running") return
            delay(1200)
            result = requestGeneration(id, "generation", null)
            currentCoroutineContext().ensureActive()
        update(id) { it.copy(generation = result, imageChoice = if (result.optString("status") == "ready") "generated" else null) }
        }
    }

    fun refresh(id: String) = run {
        mutable.value = mutable.value.copy(progress = "완성된 옷 사진을 확인하고 있어요")
        val result = requestGeneration(id, "generation", null)
        currentCoroutineContext().ensureActive()
        update(id) { it.copy(generation = result, error = null,
            imageChoice = it.imageChoice ?: if (result.optString("status") == "ready") "generated" else null) }
    }

    fun regenerate(id: String) = run {
        mutable.value = mutable.value.copy(progress = "옷장에 담기 좋게 가지런히 펴고 있어요")
        generateOne(id, UUID.randomUUID().toString())
    }

    fun include(id: String, included: Boolean) { if (!mutable.value.busy) update(id) { it.copy(included = included) } }
    fun chooseImage(id: String, choice: String?) { if (!mutable.value.busy) update(id) { it.copy(imageChoice = choice) } }
    fun editLabel(id: String, field: String, value: String) {
        if (mutable.value.busy) return
        update(id) {
            val payload = JSONObject(it.payload.toString())
            payload.getJSONObject("labels").put(field, value).put("${field}_basis", JSONObject.NULL)
            it.copy(payload = payload)
        }
    }
    fun edit(id: String, payload: JSONObject) { if (!mutable.value.busy) update(id) { it.copy(payload = payload) } }

    fun save() = run { saveCurrent() }

    private suspend fun saveCurrent() {
        val state = mutable.value
        check(state.savedCount == 0)
        check(canSaveWornBatch(state.items))
        mutable.value = state.copy(busy = true, progress = "옷장에 차곡차곡 담고 있어요", error = null)
        val rows = state.items.filter { it.included }.map { item -> JSONObject(item.payload.toString())
            .put("id", item.id).put("image_choice", item.imageChoice).apply {
                getJSONObject("labels").put("confirmed", true)
            } }
        val result = requestPhoto(state.photo!!.getString("id"), "save",
            JSONObject().put("items", JSONArray(rows)))
        currentCoroutineContext().ensureActive()
        mutable.value = mutable.value.copy(savedCount = result.getJSONArray("items").length())
        if (mutable.value.savedCount > 0) savedDuringRegistration = true
        // 배치 전체에 한 번만 묻는다.
        if (result.optBoolean("rating_prompt")) onRatingPrompt()
    }

    /** Snapshot every photo for a single vertical review, preserving each request identity. */
    fun photos(): List<WornBatchState> = if (drafts.isEmpty()) listOf(mutable.value) else
        drafts.indices.map { if (it == mutablePhotoIndex.value) mutable.value else drafts[it].state }

    private fun checkpoint() {
        if (mutablePhotoIndex.value in drafts.indices)
            drafts[mutablePhotoIndex.value] = PhotoDraft(mutable.value.copy(busy = false), upload, uploadId)
    }

    fun selectForPhoto(index: Int, id: String) {
        if (mutable.value.busy) return
        if (drafts.isNotEmpty()) selectPhoto(index)
        select(id)
    }

    fun focusItem(id: String) {
        if (mutable.value.busy) return
        val index = photos().indexOfFirst { photo -> photo.items.any { it.id == id } }
        if (index >= 0 && drafts.isNotEmpty()) selectPhoto(index)
    }

    fun retryPhoto(index: Int) {
        if (mutable.value.busy) return
        if (drafts.isNotEmpty()) selectPhoto(index)
        retrySelectedPhoto()
    }

    fun generateAll() = run {
        checkpoint()
        for (index in photos().indices) {
            if (drafts.isNotEmpty()) activatePhoto(index)
            mutable.value = mutable.value.copy(busy = true)
            if (mutable.value.savedCount == 0 && mutable.value.selected.isNotEmpty() && mutable.value.items.isEmpty()) {
                try { generateCurrent() }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) {
                    if (error is com.swpp.stylemate.data.AuthException) throw error
                    mutable.value = mutable.value.copy(error = error.message ?: "사진을 준비하지 못했어요.")
                }
            }
            checkpoint()
        }
    }

    fun saveAll() = run {
        checkpoint()
        for (index in photos().indices) {
            if (drafts.isNotEmpty()) activatePhoto(index)
            mutable.value = mutable.value.copy(busy = true)
            if (mutable.value.savedCount == 0 && mutable.value.items.any { it.included }) {
                try { saveCurrent() }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (error: Exception) {
                    if (error is com.swpp.stylemate.data.AuthException) throw error
                    mutable.value = mutable.value.copy(error = error.message ?: "옷을 저장하지 못했어요. 다시 시도해 주세요.")
                }
            }
            checkpoint()
        }
    }

    fun reset() {
        job?.cancel()
        savedDuringRegistration = false
        photoLoaders = emptyList()
        drafts.clear()
        mutablePhotoCount.value = 0
        mutablePhotoIndex.value = 0
        upload = null
        uploadId = UUID.randomUUID().toString()
        mutable.value = WornBatchState()
    }
}
