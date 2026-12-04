// AI-generated with Claude Code (Claude Opus 5.5), 2026-12-03, reviewed by Dongkun Moon
package com.swpp.stylemate

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.dp
import com.swpp.stylemate.data.chat.*
import com.swpp.stylemate.data.recommendation.*
import com.swpp.stylemate.data.usage.RatingAnswer
import com.swpp.stylemate.data.usage.RatingTask
import com.swpp.stylemate.ui.chat.*
import com.swpp.stylemate.ui.components.RatingDialog
import com.swpp.stylemate.ui.theme.StyleMateTheme
import com.swpp.stylemate.ui.wardrobe.OutfitDressed
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test

/** Rating a feature, the reasons after a chat edit, and holding a styled look to spread it out. */
class SmallInteractionsTest {
    @get:Rule val compose = createComposeRule()

    private val items = listOf(OutfitGarment("o", "outerwear", "코트", "", ""), OutfitGarment("t", "top", "셔츠", "", ""),
        OutfitGarment("b", "bottom", "슬랙스", "", ""))
    private val outfit = Outfit("id", "o+t+b", 80, items, emptyList(), false, "", null, "")

    @Test fun aRatingIsGivenInHalfStarsAndClosesOnlyWithItsButtons() {
        val answers = mutableListOf<Pair<RatingAnswer, Boolean>>()
        val skips = mutableListOf<Boolean>()
        compose.setContent { StyleMateTheme { RatingDialog(RatingTask.VIRTUAL_FITTING, { a, hide -> answers += a to hide }, { skips += it }) } }
        compose.onNodeWithText("방금 '가상 피팅' 어떠셨나요?").assertIsDisplayed()
        compose.onNodeWithContentDescription("대기시간", substring = true)
            .performSemanticsAction(SemanticsActions.SetProgress) { it(3.5f) }
        compose.onNodeWithContentDescription("완성도", substring = true).performTouchInput { click(centerRight - androidx.compose.ui.geometry.Offset(1f, 0f)) }
        compose.onNodeWithText("건너뛰기").performClick()
        compose.onNodeWithText("같은 평가 다시 보지 않기").performClick()
        compose.onNodeWithText("제출").performClick()
        compose.runOnIdle {
            assertEquals(listOf(false), skips)
            assertEquals(listOf(RatingAnswer(3.5, 5.0, 0.0) to true), answers)
        }
    }

    @Test fun aChatEditSaysWhyEachGarmentChanged() {
        val result = ChatResult("updated", "코디를 바꿨어요.", outfit, setOf("t"), emptySet(), emptySet(), emptyList(),
            changes = listOf(ChatChange("top", "셔츠", "니트", "요청하신 더 밝은 색으로 바꿨어요 (블루 → 핑크)."),
                ChatChange("outerwear", null, "코트", "체감 6°라 아우터를 더했어요.")))
        val turn = ChatTurn(request = ChatRequest(outfit, emptySet(), setOf("brighter"), "", org.json.JSONObject(), null, null, emptyList(), emptyList()), result = result, loading = false)
        compose.setContent { StyleMateTheme { ChatScreen(ChatState(source = outfit, current = outfit, turns = listOf(turn)),
            {}, {}, {}, {}, {}, {}, {}, {}, {}, {}, photo = { _, m -> Box(m.background(Color.LightGray)) }) } }
        compose.onNodeWithTag("chat-conversation").performScrollToNode(hasText("바뀐 이유"))
        compose.onNodeWithText("요청하신 더 밝은 색으로 바꿨어요", substring = true).assertExists()
        compose.onNodeWithText("체감 6°라 아우터를 더했어요.").assertExists()
    }

    @Test fun holdingAStyledLookSpreadsTheGarmentsApartAndLettingGoBringsThemBack() {
        compose.setContent { StyleMateTheme { Box(Modifier.size(320.dp, 420.dp)) {
            OutfitDressed(items, photo = { _, m -> Box(m.background(Color.Gray)) })
        } } }
        fun box(name: String) = compose.onNodeWithContentDescription(name).fetchSemanticsNode().boundsInRoot
        assertTrue("layered at first", box("코트").right > box("셔츠").left)
        val look = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsActions.OnLongClick))
        look.performSemanticsAction(SemanticsActions.OnLongClick)
        compose.waitForIdle()
        assertTrue("side by side while open", box("코트").right <= box("셔츠").left)
        look.performSemanticsAction(SemanticsActions.OnLongClick)
        compose.waitForIdle()
        assertTrue("layered again", box("코트").right > box("셔츠").left)
        look.performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(2_000)
        assertTrue("spread while held", box("코트").right <= box("셔츠").left)
        look.performTouchInput { up() }
        compose.waitForIdle()
        assertTrue("back after letting go", box("코트").right > box("셔츠").left)
    }
}
