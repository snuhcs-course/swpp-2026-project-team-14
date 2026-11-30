// AI-generated with Claude Code (Claude Opus 5.5), 2026-09-24, reviewed by Dongkun Moon
package com.swpp.stylemate.data

import com.swpp.stylemate.data.network.SchoolGateway
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONException
import org.json.JSONObject
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Calls the Django body-analysis endpoint (`POST /api/body-profile/analyze/`,
 * docs/body-analysis/02-design.md §7) with the two photos and the user's inputs.
 */
class RemoteBodyAnalyzer(
    baseUrl: String,
    private val client: OkHttpClient = defaultClient(),
    private val account: AccountAccess? = null,
) : BodyAnalyzer {

    private val endpoint = baseUrl.trimEnd('/') + "/api/body-profile/analyze/"

    override suspend fun analyze(input: AnalysisInput, photos: BodyPhotos): AnalysisResult =
        withContext(Dispatchers.IO) {
            val jpeg = "image/jpeg".toMediaType()
            val body = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("front_photo", "front.jpg", photos.frontJpeg.toRequestBody(jpeg))
                .addFormDataPart("side_photo", "side.jpg", photos.sideJpeg.toRequestBody(jpeg))
                .addFormDataPart("height_cm", input.heightCm.toString())
                .addFormDataPart("gender", input.gender.name.lowercase())
                .apply { input.weightKg?.let { addFormDataPart("weight_kg", it.toString()) } }
                .build()
            val access = checkNotNull(account) { "로그인이 필요해요." }
            val request = Request.Builder().url(endpoint).header("Authorization", access.authorization()).post(body).build()

            val (status, text) = try {
                SchoolGateway.prepare(endpoint, "POST")
                currentCoroutineContext().ensureActive()
                access.authorization()
                client.newCall(request).execute().use {
                    SchoolGateway.onResponse(endpoint, it.code)
                    access.checkResponse(it.code)
                    it.code to it.body?.string().orEmpty()
                }
            } catch (e: IOException) {
                throw BodyAnalysisException(NETWORK_ERROR, "network", e)
            }
            parseResponse(status, text)
        }

    companion object {
        const val NETWORK_ERROR = "서버에 연결하지 못했어요. 인터넷 연결을 확인하고 다시 시도해주세요."
        const val SERVER_ERROR = "분석 중 문제가 생겼어요. 잠시 후 다시 시도해주세요."

        fun defaultClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS) // first request loads the pose model
            .writeTimeout(60, TimeUnit.SECONDS)
            .followRedirects(false).followSslRedirects(false)
            .build()

        /** Maps an HTTP status + JSON body to a result, or throws with the server's Korean hint. */
        fun parseResponse(status: Int, text: String): AnalysisResult {
            val json = try {
                JSONObject(text)
            } catch (e: JSONException) {
                throw BodyAnalysisException(SERVER_ERROR, "invalid_response", e)
            }
            if (status != 200) {
                val hint = json.optString("hint").ifBlank { SERVER_ERROR }
                throw BodyAnalysisException(hint, json.optString("error").ifBlank { null })
            }
            return try {
                parseSuccess(json)
            } catch (e: JSONException) {
                throw BodyAnalysisException(SERVER_ERROR, "invalid_response", e)
            } catch (e: IllegalArgumentException) { // unknown enum value, e.g. a new confidence level
                throw BodyAnalysisException(SERVER_ERROR, "invalid_response", e)
            }
        }

        /** A 200 body. Throws JSONException / IllegalArgumentException on a malformed one. */
        private fun parseSuccess(json: JSONObject): AnalysisResult {
            val byKey = MeasurementType.entries.associateBy { it.apiKey }
            val items = json.getJSONArray("measurements")
            val measurements = (0 until items.length()).mapNotNull { i ->
                val item = items.getJSONObject(i)
                val type = byKey[item.getString("type")] ?: return@mapNotNull null
                BodyMeasurement(
                    type = type,
                    valueCm = item.getDouble("value_cm"),
                    confidence = Confidence.valueOf(item.getString("confidence").uppercase()),
                )
            }
            val codes = json.optJSONArray("warnings")
            val warnings = (0 until (codes?.length() ?: 0)).map { warningText(codes!!.getString(it)) }
            val clothing = json.optJSONObject("clothing")?.let {
                DetectedClothing(topLoose = it.optString("top") == "loose", bottomLoose = it.optString("bottom") == "loose")
            } ?: DetectedClothing()
            val reference = json.optJSONObject("reference")?.let { ref ->
                val values = ref.optJSONObject("measurements")
                ReferenceMeasurements(
                    body = ref.optString("body"),
                    heightCm = ref.optDouble("height_cm"),
                    values = values?.keys()?.asSequence()
                        ?.mapNotNull { key -> byKey[key]?.let { it to values.getDouble(key) } }
                        ?.toMap().orEmpty(),
                )
            }
            return AnalysisResult(measurements, warnings.distinct(), clothing, reference)
        }
    }
}

private const val RETAKE_TIGHT = "속옷이나 몸에 붙는 옷으로 다시 찍으면 더 정확해요."

/** User-facing text for backend warning codes. */
fun warningText(code: String): String = when (code) {
    "loose_top" -> "상의가 헐렁한 것 같아요. 가슴·허리 등 상체 둘레가 정확하지 않을 수 있어요. $RETAKE_TIGHT"
    "loose_bottom" -> "하의가 헐렁한 것 같아요. 엉덩이·허벅지·다리 길이가 정확하지 않을 수 있어요. $RETAKE_TIGHT"
    "no_weight" -> "몸무게를 입력하면 둘레 치수가 더 정확해져요."
    "estimated_from_size" -> "사진으로 재기 어려운 치수는 키·몸무게·성별로 추정했어요. '정확도 낮음'으로 표시된 치수는 직접 수정할 수 있어요."
    "arms_touching_body" -> "팔이 몸에 붙어 있어 일부 팔 치수를 재지 못했어요. 팔을 몸에서 조금 더 떼고 찍어주세요."
    "crotch_not_found" -> "다리 사이가 잘 보이지 않아 다리 길이가 부정확할 수 있어요. 다리를 조금 벌리고 찍어주세요."
    else -> "일부 치수의 정확도가 낮을 수 있어요."
}
