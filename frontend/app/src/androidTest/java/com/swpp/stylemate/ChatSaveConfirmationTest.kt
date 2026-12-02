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
import com.swpp.stylemate.ui.theme.StyleMateTheme
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Issue #131: what "코디북에 저장해줘" did, under the reply. */
class ChatSaveConfirmationTest {
    @get:Rule val compose = createComposeRule()

    /** Set `-e holdMs 15000` to keep each screen up long enough for a screenshot. */
    private fun hold() {
        val ms = androidx.test.platform.app.InstrumentationRegistry.getArguments().getString("holdMs")?.toLongOrNull() ?: 0
        if (ms > 0) { compose.waitForIdle(); Thread.sleep(ms) }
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
        compose.onNodeWithText("코디북에 담긴 코디").assertIsDisplayed()
        compose.onNodeWithText("코디북 저장").assertIsDisplayed()
        hold()
        compose.onNodeWithTag("chat-save-toggle").assertTextContains("저장됨").performClick()
        compose.runOnIdle { assertEquals(1, toggled) }
    }

    @Test fun eachChangedOutfitOffersSavingWithoutTypingIt() {
        val start = Outfit("o1", "w:a+w:b", 78, listOf(OutfitGarment("a", "top", "코튼 셔츠", "", ""),
            OutfitGarment("b", "bottom", "데님 팬츠", "", "")), emptyList(), false, "", null, "")
        val edited = Outfit("chat-1", "w:c+w:b", 80, listOf(OutfitGarment("c", "top", "노란색 셔츠", "", ""),
            OutfitGarment("b", "bottom", "데님 팬츠", "", "")), emptyList(), false, "", null, "")
        val request = ChatRequest(start, emptySet(), setOf("brighter"), "", JSONObject(), null, null, emptyList(), emptyList())
        val turn = ChatTurn(request = request, loading = false, result = ChatResult("updated", "코디를 바꿨어요.", edited,
            setOf("c"), emptySet(), emptySet(), emptyList()))
        var state by mutableStateOf(ChatState(source = start, current = edited, turns = listOf(turn)))
        val saves = mutableListOf<String>()
        compose.setContent { StyleMateTheme { ChatScreen(state, {}, {}, {}, {}, {}, {}, {}, {}, {}, onSave = { saves += it.key },
            photo = { _, m -> Box(m.background(Color(0xFFE8E5E0))) }) } }
        // One toggle: tap to save, tap again to take it out (no separate 되돌리기).
        compose.onNodeWithTag("chat-save-toggle").assertTextContains("저장").assertIsDisplayed().performClick()
        compose.runOnIdle { assertEquals(listOf(edited.key), saves); state = state.copy(savedKeys = setOf(edited.key)) }
        compose.onNodeWithText("코디북에 담긴 코디").assertIsDisplayed()
        compose.onNodeWithTag("chat-save-toggle").assertTextContains("저장됨").performClick()
        compose.runOnIdle { assertEquals(listOf(edited.key, edited.key), saves) }
    }
}
