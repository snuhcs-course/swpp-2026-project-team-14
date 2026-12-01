package com.swpp.stylemate.data.chat

import com.swpp.stylemate.data.network.SchoolGateway
import com.swpp.stylemate.data.recommendation.ErrorMessages
import com.swpp.stylemate.data.recommendation.Outfit
import com.swpp.stylemate.data.recommendation.OutfitApiException
import com.swpp.stylemate.data.recommendation.OutfitRepository
import com.swpp.stylemate.data.recommendation.Weather
import com.swpp.stylemate.data.AccountAccess
import com.swpp.stylemate.data.AuthException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

data class ChatRequest(
    val current: Outfit,
    val lockedIds: Set<String>,
    val directions: Set<String>,
    val text: String,
    val body: JSONObject,
    val weather: Weather?,
    val preference: JSONObject?,
    val history: List<Pair<String, String>>,
    val seenKeys: List<String>,
)

data class ChatResult(
    val status: String,
    val message: String,
    val outfit: Outfit?,
    val changedIds: Set<String>,
    val lockedIds: Set<String>,
    val unlockIds: Set<String>,
    val notes: List<String>,
    val changes: List<ChatChange> = emptyList(),
    /** "save" or "unsave" when the request asked for the 코디북 ("코디북에 저장해줘"); the app does it. */
    val saveAction: String? = null,
)

/** Why one garment changed in a chat edit: before and after names (null when added or removed) and the reason. */
data class ChatChange(val slot: String, val from: String?, val to: String?, val reason: String)

class ChatRepository(
    baseUrl: String,
    private val account: AccountAccess,
    private val client: OkHttpClient = OkHttpClient.Builder().connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(40, TimeUnit.SECONDS).callTimeout(50, TimeUnit.SECONDS)
        .followRedirects(false).followSslRedirects(false).build(),
) {
    private val base = baseUrl.trimEnd('/')

    suspend fun edit(input: ChatRequest): ChatResult {
        val body = JSONObject().put("body", input.body)
            .put("garment_ids", JSONArray(input.current.items.map { it.garmentId }))
            .put("locked_ids", JSONArray(input.lockedIds.toList()))
            .put("directions", JSONArray(input.directions.toList()))
            .put("text", input.text)
            .put("preference", input.preference ?: JSONObject.NULL)
            .put("seen_keys", JSONArray(input.seenKeys.takeLast(60)))
            .put("history", JSONArray(input.history.takeLast(6).map { (role, text) ->
                JSONObject().put("role", role).put("text", text.take(500))
            }))
        if (input.weather != null) body.put("weather", input.weather.json) else body.put("temp", 18)
        val json = post("/api/outfits/chat/", body)
        currentCoroutineContext().ensureActive()
        return try {
            ChatResult(json.getString("status"), json.getString("message"),
                json.optJSONObject("outfit")?.let(OutfitRepository::parseOutfit),
                strings(json, "changed_ids").toSet(), input.lockedIds,
                strings(json, "unlock_ids").toSet(), strings(json, "notes"), changes(json),
                json.optString("save_action").takeIf { it == "save" || it == "unsave" })
        } catch (e: JSONException) {
            throw OutfitApiException("INVALID_RESPONSE", "응답을 읽지 못했어요. 다시 시도해 주세요.")
        }
    }

    suspend fun save(outfit: Outfit, saveId: String): Outfit = try {
        OutfitRepository.parseOutfit(post("/api/outfits/", JSONObject()
            .put("garment_ids", JSONArray(outfit.items.map { it.garmentId }))
            .put("source", "chat").put("name", "대화로 만든 코디")
            .put("context", JSONObject().put("chat_save_id", saveId))))
    } catch (e: JSONException) {
        throw OutfitApiException("INVALID_RESPONSE", "저장 결과를 확인하지 못했어요. 다시 시도해 주세요.")
    }

    /** Takes a chat outfit back out of the 코디북 (the outfit row stays, as for the 코디북 tab). */
    suspend fun unsave(outfitId: String) {
        request("PUT", "/api/outfits/$outfitId/", JSONObject().put("saved", false))
    }

    /** Read the persisted chat rating, independently of the Codi Book rating. */
    suspend fun feedbackState(outfit: Outfit): String? {
        val json = post("/api/outfits/chat/feedback/state/", JSONObject()
            .put("garment_ids", JSONArray(outfit.items.map { it.garmentId })))
        return try {
            if (json.getString("key") != outfit.key || !json.has("feedback")) throw JSONException("Invalid key")
            if (json.isNull("feedback")) null else json.getString("feedback").also {
                if (it !in setOf("liked", "disliked")) throw JSONException("Invalid feedback")
            }
        } catch (e: JSONException) {
            throw OutfitApiException("INVALID_RESPONSE", "만족도를 불러오지 못했어요. 다시 시도해 주세요.")
        }
    }

    /** 채팅 추천 코디의 만족도(liked / disliked / null=취소)를 저장하고 갱신된 취향을 반환한다. */
    suspend fun feedback(outfit: Outfit, value: String?, preference: JSONObject?): Pair<Outfit, JSONObject> {
        val json = post("/api/outfits/chat/feedback/", JSONObject()
            .put("garment_ids", JSONArray(outfit.items.map { it.garmentId }))
            .put("feedback", value ?: JSONObject.NULL)
            .put("preference", preference ?: JSONObject.NULL))
        return try {
            OutfitRepository.parseOutfit(json.getJSONObject("outfit")) to json.getJSONObject("preference")
        } catch (e: JSONException) {
            throw OutfitApiException("INVALID_RESPONSE", "만족도를 저장하지 못했어요. 다시 시도해 주세요.")
        }
    }

    private suspend fun post(path: String, body: JSONObject): JSONObject = request("POST", path, body)

    private suspend fun request(method: String, path: String, body: JSONObject): JSONObject = withContext(Dispatchers.IO) {
        val authorization = try { account.authorization() }
            catch (e: AuthException) { throw OutfitApiException(e.code, e.message.orEmpty()) }
        val request = Request.Builder().url(base + path)
            .header("Authorization", authorization)
            .method(method, body.toString().toRequestBody("application/json".toMediaType())).build()
        val (status, text) = try {
            SchoolGateway.prepare(base + path, method)
            currentCoroutineContext().ensureActive()
            account.authorization()
            client.newCall(request).execute().use {
                SchoolGateway.onResponse(base + path, it.code)
                it.code to it.body?.string().orEmpty()
            }
        } catch (e: AuthException) {
            throw OutfitApiException(e.code, e.message.orEmpty())
        } catch (e: java.io.InterruptedIOException) {
            // The model call can take a while; a timeout is not the same as no connection.
            throw OutfitApiException("TIMEOUT", ErrorMessages.TIMEOUT)
        } catch (e: IOException) {
            throw OutfitApiException("NETWORK", ErrorMessages.NETWORK)
        }
        try { account.checkResponse(status) }
        catch (e: AuthException) { throw OutfitApiException(e.code, e.message.orEmpty()) }
        if (status !in 200..299) {
            val error = try { JSONObject(text) } catch (e: JSONException) { JSONObject() }
            val code = error.optString("error").ifBlank { "HTTP_$status" }
            // The server's own hint when it has one; otherwise what the status means and what to do next.
            throw OutfitApiException(code, error.optString("hint").ifBlank {
                ErrorMessages.forCode(code) ?: ErrorMessages.forCode("HTTP_$status")
                    ?: "요청을 처리하지 못했어요. 화면을 닫았다가 다시 시도해 주세요." })
        }
        try { JSONObject(text) }
        catch (e: JSONException) { throw OutfitApiException("INVALID_RESPONSE", ErrorMessages.INVALID_RESPONSE) }
    }

    private fun changes(json: JSONObject): List<ChatChange> {
        val rows = json.optJSONArray("changes") ?: return emptyList()  // older servers send none
        return (0 until rows.length()).map { rows.getJSONObject(it) }.map { row ->
            ChatChange(row.getString("slot"), row.optString("from").takeIf { !row.isNull("from") && it.isNotBlank() },
                row.optString("to").takeIf { !row.isNull("to") && it.isNotBlank() }, row.getString("reason"))
        }
    }

    private fun strings(json: JSONObject, key: String): List<String> =
        json.optJSONArray(key)?.let { array -> (0 until array.length()).map { array.getString(it) } } ?: emptyList()
}
