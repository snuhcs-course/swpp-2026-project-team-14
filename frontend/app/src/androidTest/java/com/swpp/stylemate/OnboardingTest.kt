package com.swpp.stylemate

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.swpp.stylemate.data.*
import com.swpp.stylemate.ui.LocalAccountAccess
import com.swpp.stylemate.ui.profile.*
import com.swpp.stylemate.ui.theme.StyleMateTheme
import okhttp3.*
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONArray
import org.json.JSONObject
import org.junit.*
import org.junit.Assert.*
import java.io.File
import java.util.UUID

class OnboardingTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var root: File
    private lateinit var store: LocalUserStore
    private lateinit var repository: AuthRepository
    private var rejectPatch = false
    private var patches = 0
    @Volatile private var photoUploads = 0
    @Volatile private var hasSavedGarments = false
    private val registrationModels = androidx.lifecycle.ViewModelStore()

    @Before fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        root = File(context.cacheDir, "onboarding-test-${UUID.randomUUID()}").apply { mkdirs() }
        store = LocalUserStore.inDirectory(root, ACCOUNT_ID)
        var user = AccountUser(ACCOUNT_ID, "member_1", null, StyleProfile()).json()
        val client = OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            check(request.header("Authorization") == "Bearer ${"a".repeat(43)}")
            var code = 200
            val body = when (request.url.encodedPath) {
                "/api/users/me/" -> {
                    if (request.method == "PATCH") {
                        patches++
                        if (rejectPatch) code = 503
                        else {
                            val buffer = okio.Buffer(); request.body!!.writeTo(buffer)
                            val patch = JSONObject(buffer.readUtf8())
                            patch.keys().forEach { user.put(it, patch.get(it)) }
                        }
                    }
                    if (code == 200) JSONObject().put("user", user).toString() else "{}"
                }
                "/api/wardrobe/items/" -> JSONObject().put("items", JSONArray().apply {
                    if (hasSavedGarments) put(JSONObject().put("id", "saved-top")
                        .put("attributes", JSONObject().put("category", "top")))
                }).put("next", JSONObject.NULL).toString()
                else -> "{}"
            }
            Response.Builder().request(request).protocol(Protocol.HTTP_1_1).code(code).message("test")
                .body(body.toResponseBody("application/json".toMediaType())).build()
        }.build()
        repository = authenticatedRepository(client) { store.cacheAccountProfile(it) }
    }
    @After fun cleanup() { registrationModels.clear(); root.deleteRecursively() }
    private fun model() = BodyProfileViewModel(FakeBodyAnalyzer(0), LocalBodyProfileStore(store), repository.account())

    @Test fun completionCanBeRevisitedWithoutRegisteringAnotherPhoto() {
        hasSavedGarments = true
        val current = model()
        current.moveOnboarding(8)
        compose.setContent { StyleMateTheme { CompositionLocalProvider(LocalAccountAccess provides checkNotNull(repository.account())) {
            OnboardingRoute(current, store)
        } } }
        compose.waitUntil(5000) { compose.onAllNodesWithText("등록한 옷 1벌").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithContentDescription("뒤로").performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithText("등록한 옷으로 계속하기").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("등록한 옷으로 계속하기").performClick()
        compose.waitUntil(5000) { current.onboarding.value.step == 8 }
        compose.waitUntil(5000) { compose.onAllNodesWithText("홈으로 가기").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("홈으로 가기").performClick()
        compose.waitUntil(5000) { store.onboarding().completed }
    }

    @Test fun primaryPhotoPickerConfirmsDraftReplacementEvenWithSavedGarments() {
        var launches = 0
        var continued = false
        val registry = object : androidx.activity.result.ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int,
                contract: androidx.activity.result.contract.ActivityResultContract<I, O>, input: I,
                options: androidx.core.app.ActivityOptionsCompat?) { launches++ }
        }
        val owner = object : androidx.activity.result.ActivityResultRegistryOwner {
            override val activityResultRegistry = registry
        }
        val registration = com.swpp.stylemate.ui.wardrobe.WornBatchViewModel(
            uploadPhoto = { _, _ -> JSONObject().put("id", "photo").put("status", "ready")
                .put("candidates", JSONArray().put(JSONObject().put("id", "garment"))) },
            requestPhoto = { _, _, _ -> error("unexpected request") },
            requestGeneration = { _, _, _ -> error("unexpected generation") })
        registrationModels.put("replacement", registration)
        compose.setContent { StyleMateTheme { CompositionLocalProvider(
            androidx.activity.compose.LocalActivityResultRegistryOwner provides owner) {
            com.swpp.stylemate.ui.wardrobe.WornRegistration(checkNotNull(repository.account()), {}, {},
                providedModel = registration, onContinueWithSaved = { continued = true })
        } } }
        compose.runOnIdle { registration.detectSources(listOf(suspend { null to byteArrayOf(1) })) }
        compose.waitUntil(5000) { !registration.state.value.busy && registration.hasPhotoDrafts() }
        compose.runOnIdle { registration.select("garment") }
        compose.onNodeWithText("사진 고르기").performClick()
        compose.onNodeWithText("사진을 새로 선택할까요?").assertExists()
        compose.runOnIdle { assertEquals(0, launches); assertFalse(continued) }
        compose.onNodeWithText("취소").performClick()
        compose.runOnIdle { assertTrue(registration.hasPhotoDrafts()); assertEquals(0, launches) }
        compose.onNodeWithText("사진 고르기").performClick()
        compose.onNodeWithText("계속하기").performClick()
        compose.runOnIdle { assertEquals(1, launches); assertFalse(continued) }
    }

    @Test fun accountOnboardingSavesPreferencesResumesDraftWithoutSkipActions() {
        var current by mutableStateOf(model())
        var generation by mutableIntStateOf(0)
        val account = checkNotNull(repository.account())
        compose.setContent { StyleMateTheme { CompositionLocalProvider(LocalAccountAccess provides account) {
            key(generation) { OnboardingRoute(current, store) }
        } } }
        compose.onNodeWithText("이미 계정이 있나요? 로그인").assertDoesNotExist()
        compose.waitUntil(5000) { compose.onAllNodesWithText("시작하기").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("건너뛰기").assertDoesNotExist()
        compose.onNodeWithContentDescription("뒤로").assertDoesNotExist()
        compose.onNodeWithText("StyleMate").assertDoesNotExist()
        compose.onNodeWithText("내 옷으로, 오늘의 코디를 찾아요").assertExists()
        compose.onNodeWithText("시작하기").performClick()
        compose.onNodeWithText("와이드").performClick()
        compose.onNodeWithText("다음").performClick()
        compose.waitUntil(5_000) { current.onboarding.value.step == 3 }
        compose.onNodeWithText("캐주얼").performClick()
        compose.runOnIdle {
            store.cacheAccountProfile(AccountUser(ACCOUNT_ID, "member_1", null, StyleProfile(preferredFits = listOf("wide"))))
            current = model(); generation++
        }
        compose.onNodeWithText("캐주얼").assertIsSelected()
        compose.onNodeWithText("다음").performClick()
        compose.waitUntil(5_000) { current.onboarding.value.step == 4 }
        compose.runOnIdle {
            assertEquals(2, patches)
            assertEquals(listOf("wide"), store.style().preferredFits)
            assertEquals(listOf("casual"), store.style().preferredStyles)
        }
        compose.onNodeWithText("키 (cm) *").performScrollTo().performTextInput("170")
        compose.runOnIdle { current = model(); generation++ }
        compose.onNodeWithText("키 (cm) *").performScrollTo().assertTextContains("170")
        compose.onNodeWithText("나중에 하기").assertDoesNotExist()
        compose.onNodeWithText("건너뛰기").assertDoesNotExist()

    }

    @Test fun everyOnboardingStepKeepsTheSameProgressPositionWithoutSkip() {
        var step by mutableIntStateOf(1)
        compose.setContent { StyleMateTheme { OnboardingHeader(step, {}) } }
        val top = compose.onNodeWithText("STEP 01 / 08").fetchSemanticsNode().boundsInRoot.top
        for (value in 1..8) {
            compose.runOnIdle { step = value }
            val label = "STEP ${value.toString().padStart(2, '0')} / 08"
            assertEquals(top, compose.onNodeWithText(label).fetchSemanticsNode().boundsInRoot.top, 1f)
            compose.onNodeWithText("건너뛰기").assertDoesNotExist()
            compose.onNodeWithText("나중에 하기").assertDoesNotExist()
            compose.onNodeWithText("나중에 등록하기").assertDoesNotExist()
        }
    }

    @Test fun clothesStepDirectlyOffersPhotoSelectionWithoutAnIntermediatePage() {
        val current = model()
        current.moveOnboarding(6)
        compose.setContent { StyleMateTheme { CompositionLocalProvider(LocalAccountAccess provides checkNotNull(repository.account())) {
            OnboardingRoute(current, store)
        } } }
        compose.waitUntil(5000) { compose.onAllNodesWithText("옷 사진 고르기").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("앨범에서 최대 5장 선택").assertExists()
        compose.onNodeWithText("옷 사진을 올려주세요").assertExists()
        compose.onNodeWithText("사진 고르기").assertIsEnabled()
        compose.onNodeWithText("등록한 옷으로 계속하기").assertDoesNotExist()
        compose.onNodeWithText("등록한 옷 0벌").assertDoesNotExist()
        compose.runOnIdle { assertEquals(6, current.onboarding.value.step); assertFalse(store.onboarding().completed) }
    }

    @Test fun selectingPhotoShowsPreviewAndWaitsForExplicitAnalysis() {
        val file = File(root, "selected.png")
        val bitmap = android.graphics.Bitmap.createBitmap(40, 60, android.graphics.Bitmap.Config.ARGB_8888)
        file.outputStream().use { bitmap.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
        val registry = object : androidx.activity.result.ActivityResultRegistry() {
            override fun <I, O> onLaunch(requestCode: Int,
                contract: androidx.activity.result.contract.ActivityResultContract<I, O>, input: I,
                options: androidx.core.app.ActivityOptionsCompat?) {
                dispatchResult(requestCode, listOf(android.net.Uri.fromFile(file)))
            }
        }
        val owner = object : androidx.activity.result.ActivityResultRegistryOwner {
            override val activityResultRegistry = registry
        }
        val registration = com.swpp.stylemate.ui.wardrobe.WornBatchViewModel(
            uploadPhoto = { _, _ ->
                photoUploads++
                JSONObject().put("id", UUID.randomUUID().toString()).put("status", "failed").put("error", "IMAGE_TARGET_UNCLEAR")
            }, requestPhoto = { _, _, _ -> error("unexpected request") },
            requestGeneration = { _, _, _ -> error("unexpected generation") })
        registrationModels.put("selection", registration)
        compose.setContent { StyleMateTheme { CompositionLocalProvider(
            androidx.activity.compose.LocalActivityResultRegistryOwner provides owner) {
            com.swpp.stylemate.ui.wardrobe.WornRegistration(checkNotNull(repository.account()), {}, {}, providedModel = registration)
        } } }
        compose.onNodeWithText("사진 고르기").performClick()
        compose.onNodeWithText("선택한 사진 1장 분석하기").assertExists()
        compose.runOnIdle { assertEquals(0, photoUploads) }
        compose.onNodeWithText("제외").performScrollTo().performClick()
        compose.onNodeWithText("사진 고르기").assertExists().performClick()
        compose.waitUntil(5000) { compose.onAllNodesWithText("선택한 사진 1장 분석하기").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("선택한 사진 1장 분석하기").performClick()
        compose.waitUntil(5000) { photoUploads == 1 }
    }

    @Test fun progressCopyDoesNotChangeBeforeFourSeconds() {
        var message by mutableStateOf("사진 속 옷을 찾고 있어요")
        compose.mainClock.autoAdvance = false
        compose.setContent { StyleMateTheme { com.swpp.stylemate.ui.wardrobe.WornBusyOverlay(message) } }
        compose.mainClock.advanceTimeByFrame()
        compose.runOnIdle { message = "옷장에 차곡차곡 담고 있어요" }
        compose.mainClock.advanceTimeBy(2000)
        compose.onNodeWithText("사진 속 옷을 찾고 있어요").assertExists()
        compose.onNodeWithText("옷장에 차곡차곡 담고 있어요").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(2200)
        compose.onNodeWithText("옷장에 차곡차곡 담고 있어요").assertExists()
    }

    @Test fun reanalysisGuideHasBackAndNoSkip() {
        var returned = false
        compose.setContent { StyleMateTheme {
            CaptureGuideScreen(onStart = {}, onSkip = { returned = true }, canSkip = false)
        } }
        compose.onNodeWithText("건너뛰기").assertDoesNotExist()
        compose.onNodeWithText("사진 찍으러 가기").assertExists()
        compose.onNodeWithContentDescription("뒤로").performClick()
        compose.runOnIdle { assertTrue(returned) }
    }

    @Test fun failedAccountPreferenceSaveKeepsOnboardingStepAndAllowsRetry() {
        val current = model()
        current.moveOnboarding(2)
        rejectPatch = true
        val account = checkNotNull(repository.account())
        compose.setContent { StyleMateTheme { CompositionLocalProvider(LocalAccountAccess provides account) {
            OnboardingRoute(current, store)
        } } }
        compose.onNodeWithText("다음").performClick()
        compose.waitUntil(5_000) { current.setup.value.errorMessage != null && !current.setup.value.saving }
        compose.runOnIdle { assertEquals(2, current.onboarding.value.step); rejectPatch = false }
        compose.onNodeWithText("다음").performClick()
        compose.waitUntil(5_000) { current.onboarding.value.step == 3 }
        compose.runOnIdle { assertEquals(listOf("regular"), store.style().preferredFits) }
    }
}
