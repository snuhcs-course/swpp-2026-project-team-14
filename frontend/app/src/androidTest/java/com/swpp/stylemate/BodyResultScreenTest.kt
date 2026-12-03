// AI-generated with Claude Code (Claude Opus 5.5), 2026-12-03, reviewed by Dongkun Moon
package com.swpp.stylemate

import androidx.compose.runtime.*
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.swpp.stylemate.data.*
import com.swpp.stylemate.ui.profile.*
import com.swpp.stylemate.ui.theme.StyleMateTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** The body result after an analysis, and the same body in MY → 내 체형 정보. */
class BodyResultScreenTest {
    @get:Rule val compose = createComposeRule()

    private fun measured(gender: Gender) = runBlocking {
        FakeBodyAnalyzer(0).analyze(AnalysisInput(165, 58, gender), BodyPhotos(byteArrayOf(), byteArrayOf())).measurements
    }

    private fun result(gender: Gender = Gender.FEMALE) = SetupState(lastInput = AnalysisInput(165, 58, gender),
        gender = gender, measurements = measured(gender))

    private fun showResult(state: MutableState<SetupState>, onboarding: Boolean = false, events: MutableList<String> = mutableListOf()) {
        compose.setContent { StyleMateTheme { ReviewScreen(state.value, { events += "retake" },
            onEdit = { type, value ->
                events += "${type.name}=$value"
                state.value = state.value.copy(measurements = state.value.measurements.map {
                    if (it.type == type) it.copy(valueCm = value, editedByUser = true) else it })
            }, onFit = { state.value = state.value.copy(preferredFit = it) },
            onToggleStyle = { events += it }, onConfirm = { events += "confirm" }, onboarding = onboarding) } }
    }

    @Test fun aMeasurementIsCorrectedWithinTheRangeTheServerSaves() {
        val state = mutableStateOf(result())
        val events = mutableListOf<String>()
        showResult(state, events = events)
        compose.onNodeWithText("사진은 삭제했어요. 치수 숫자만 남아요.").assertIsDisplayed()
        compose.onAllNodesWithText("허리둘레").onFirst().performScrollTo().performClick()
        compose.onNodeWithText("몸통의 가장 가는 부분 둘레").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("수정").performScrollTo().performClick()
        compose.onNodeWithText("30~200 cm 사이로 입력").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).performTextReplacement("5")
        compose.onNodeWithText("저장").assertIsNotEnabled()
        compose.onNode(hasSetTextAction()).performTextReplacement("67.5")
        compose.onNodeWithText("저장").performClick()
        compose.runOnIdle { assertEquals(listOf("WAIST=67.5"), events) }
        compose.onAllNodesWithText("직접 수정함").onFirst().assertExists()
    }

    @Test fun theResultExplainsTheFrameAndListsEveryMeasurement() {
        val events = mutableListOf<String>()
        showResult(mutableStateOf(result()), events = events)
        compose.onNodeWithText("골격 타입").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("실루엣").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("이렇게 입으면 잘 어울려요").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("전체 치수 보기 (16)").performScrollTo().performClick()
        compose.onNodeWithContentDescription("종아리둘레 수정").performScrollTo().performClick()
        compose.onNodeWithText("종아리둘레 수정").assertIsDisplayed()
        compose.onNodeWithText("취소").performClick()
        compose.onNodeWithText("저장하기").performClick()
        compose.runOnIdle { assertEquals(listOf("confirm"), events) }
    }

    @Test fun fitAndStylesAreChosenHereOnlyWhenAnalysingAgain() {
        val events = mutableListOf<String>()
        val state = mutableStateOf(result(Gender.MALE).copy(preferredStyles = listOf("미니멀", "캐주얼", "스트릿").take(MAX_STYLES)))
        showResult(state, events = events)
        compose.onNodeWithText(PreferredFit.LOOSE.label).performScrollTo().performClick()
        compose.runOnIdle { assertEquals(PreferredFit.LOOSE, state.value.preferredFit) }
        compose.onNodeWithText("미니멀").performScrollTo().assertIsEnabled().performClick()
        compose.runOnIdle { assertEquals(listOf("미니멀"), events) }
    }

    @Test fun onboardingShowsWarningsAndContinuesWithoutThePreferences() {
        val clothing = DetectedClothing(topLoose = true)
        val input = AnalysisInput(172, null, Gender.UNSPECIFIED)
        showResult(mutableStateOf(result(Gender.UNSPECIFIED).copy(lastInput = input, detectedClothing = clothing,
            warnings = FakeBodyAnalyzer.warningsFor(input, clothing), errorMessage = "저장하지 못했어요.")), onboarding = true)
        compose.onNodeWithText("저장하지 못했어요.").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("확인하고 계속하기").assertIsDisplayed()
        compose.onNodeWithText("선호 핏").assertDoesNotExist()
        compose.onNodeWithText("골격 타입").assertDoesNotExist()  // a loose top hides what it would distort
    }

    @Test fun benchmarkPhotosShowTheAccuracyAndAWrongHeight() {
        val body = result()
        val truth = ReferenceMeasurements("F1", 170.0, body.measurements.associate { it.type to it.valueCm })
        showResult(mutableStateOf(body.copy(reference = truth)))
        compose.onNodeWithText("벤치마크 모델 F1 사진이에요.", substring = true).performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("이 모델의 실제 키는 170 cm예요.", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test fun waitingForTheAnalysisSaysThePhotosAreDeleted() {
        compose.mainClock.autoAdvance = false  // the progress indicator never stops
        compose.setContent { StyleMateTheme { AnalyzingScreen() } }
        compose.onNodeWithText("분석이 끝나는 즉시 사진을 삭제해요").assertIsDisplayed()
    }

    private fun openBody(profile: BodyProfile?, onReanalyze: () -> Unit = {}, remove: (suspend () -> String?)? = null) {
        compose.setContent { StyleMateTheme { MyProfileScreen(profile, StyleProfile(), { null }, onReanalyze, {},
            username = "member_1", onDeleteRemote = remove) } }
        compose.onNodeWithText("내 체형 정보").performClick()
    }

    @Test fun theSavedBodyIsShownAndAFailedDeletionKeepsIt() {
        var attempts = 0
        val profile = BodyProfile(AnalysisInput(165, 58, Gender.FEMALE), measured(Gender.FEMALE), PreferredFit.REGULAR, emptyList())
        openBody(profile, remove = { attempts++; if (attempts == 1) "인터넷 연결을 확인해 주세요." else null })
        compose.onNodeWithText("165 cm").assertIsDisplayed()
        compose.onNodeWithText("골격 타입").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("체형 프로필 삭제").performScrollTo().performClick()
        compose.onNodeWithText("삭제").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("인터넷 연결을 확인해 주세요.").fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText("삭제").performClick()
        compose.waitUntil(5_000) { compose.onAllNodesWithText("체형 프로필을 삭제할까요?").fetchSemanticsNodes().isEmpty() }
        compose.runOnIdle { assertEquals(2, attempts) }
        compose.onNodeWithText("나의 취향").assertIsDisplayed()  // back on MY
    }

    @Test fun withoutABodyTheScreenOffersTheAnalysis() {
        var started = false
        openBody(null, onReanalyze = { started = true })
        compose.onNodeWithText("체형 분석 시작하기").performClick()
        compose.runOnIdle { assertTrue(started) }
    }
}
