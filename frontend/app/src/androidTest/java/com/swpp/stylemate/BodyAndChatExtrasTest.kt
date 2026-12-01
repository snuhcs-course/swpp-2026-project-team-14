// AI-generated with Claude Code (Claude Opus 5.5), 2026-12-01, reviewed by Dongkun Moon
package com.swpp.stylemate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.swpp.stylemate.data.*
import com.swpp.stylemate.data.chat.ChatRequest
import com.swpp.stylemate.data.chat.ChatResult
import com.swpp.stylemate.data.recommendation.Outfit
import com.swpp.stylemate.data.recommendation.OutfitGarment
import com.swpp.stylemate.ui.chat.ChatScreen
import com.swpp.stylemate.ui.chat.ChatState
import com.swpp.stylemate.ui.chat.ChatTurn
import com.swpp.stylemate.ui.profile.*
import com.swpp.stylemate.ui.theme.StyleMateTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Issue #131: chat save confirmation, frame type, accuracy help and the photo-deletion notice. */
class BodyAndChatExtrasTest {
    @get:Rule val compose = createComposeRule()

    /** Set `-e holdMs 15000` to keep each screen up long enough for a screenshot. */
    private fun hold() {
        val ms = androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("holdMs")?.toLongOrNull() ?: 0
        if (ms > 0) { compose.waitForIdle(); Thread.sleep(ms) }
    }

    private val measurements = listOf(
        MeasurementType.SHOULDER_WIDTH to 35.0, MeasurementType.CHEST to 80.0, MeasurementType.WAIST to 60.0,
        MeasurementType.HIP to 96.0, MeasurementType.WRIST to 14.5, MeasurementType.BICEP to 24.5,
        MeasurementType.THIGH to 55.0, MeasurementType.INSEAM to 72.0,
    ).map { (type, value) -> BodyMeasurement(type, value, if (type == MeasurementType.WAIST) Confidence.LOW else Confidence.MEDIUM) }

    @Test fun photoScreenLeadsWithTheDeletionNotice() {
        compose.setContent { StyleMateTheme { PhotoInputScreen(
            SetupState(heightText = "160", weightText = "50", gender = Gender.FEMALE), {}, { _, _ -> }, {}, {}, {}) } }
        compose.onNodeWithText("사진은 분석 즉시 삭제돼요").assertIsDisplayed()
        compose.onNodeWithText("즉시 삭제").assertIsDisplayed()
        hold()
    }

    @Test fun frameTypeAndAccuracyHelpOnTheResult() {
        var measuring: MeasurementType? = null
        compose.setContent { StyleMateTheme { Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp)) {
            BodyFrameSection(bodyFrameOf(measurements, 160, Gender.FEMALE))
            AccuracyBoostSection(measurements, DetectedClothing(topLoose = true), estimated = true, onRetake = {},
                onMeasure = { measuring = it.type })
        } } }
        compose.onNodeWithText("웨이브").assertIsDisplayed()
        compose.onNodeWithText("치수 비율로 본 경향", substring = true).performScrollTo().assertIsDisplayed()
        hold()
        compose.onNodeWithText("몸에 붙는 옷으로 다시 찍기").performScrollTo().assertIsDisplayed()
        compose.onAllNodesWithText("입력")[1].performScrollTo().performClick()
        compose.runOnIdle { assertEquals(MeasurementType.WAIST, measuring) }
        hold()
    }

    @Test fun chatShowsWhatTheSaveRequestDid() {
        val outfit = Outfit("o1", "w:a+w:b", 78, listOf(OutfitGarment("a", "top", "코튼 셔츠", "", ""),
            OutfitGarment("b", "bottom", "데님 팬츠", "", "")), emptyList(), true, "데일리 코디", null, "")
        val request = ChatRequest(outfit, emptySet(), emptySet(), "코디북에 저장해줘", JSONObject(), null, null, emptyList(), emptyList())
        val turn = ChatTurn(request = request, loading = false, savedOutfit = outfit,
            result = ChatResult("save", "지금 코디를 코디북에 저장할게요.", null, emptySet(), emptySet(), emptySet(), emptyList(),
                saveAction = "save"))
        var state by mutableStateOf(ChatState(source = outfit, current = outfit, turns = listOf(turn),
            savedKeys = setOf(outfit.key), savedIds = mapOf(outfit.key to "o1")))
        var toggled = 0
        compose.setContent { StyleMateTheme { ChatScreen(state, {}, {}, {}, {}, {}, {}, {}, {}, {}, onSave = { toggled++ },
            photo = { _, m -> Box(m.background(Color(0xFFE8E5E0))) }) } }
        compose.onNodeWithText("코디북에 저장됐어요").assertIsDisplayed()
        compose.onNodeWithText("코디북 저장").assertIsDisplayed()
        hold()
        compose.onNodeWithText("되돌리기").performClick()
        compose.runOnIdle { assertEquals(1, toggled) }
    }
}
