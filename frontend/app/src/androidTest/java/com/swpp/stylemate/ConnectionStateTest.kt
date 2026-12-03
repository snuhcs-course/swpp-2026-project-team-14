// AI-generated with Claude Code (Claude Opus 5.5), 2026-12-01, reviewed by Dongkun Moon
package com.swpp.stylemate

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.swpp.stylemate.ui.components.ConnectionBanner
import com.swpp.stylemate.ui.components.ConnectionErrorState
import com.swpp.stylemate.ui.components.RetryWhenOnline
import com.swpp.stylemate.ui.theme.StyleMateTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

/** Issue #133: offline and server-down states say which it is and retry. */
class ConnectionStateTest {
    @get:Rule val compose = createComposeRule()

    @Test fun offlineAndServerDownSayWhichAndRetry() {
        var online by mutableStateOf(false)
        var retries = 0
        compose.setContent { StyleMateTheme { Column {
            ConnectionErrorState(online, { retries++ })
        } } }
        compose.onNodeWithText("인터넷에 연결되어 있지 않아요").assertIsDisplayed()
        compose.onNodeWithText("자동으로 다시 불러올게요", substring = true).assertIsDisplayed()
        compose.onNodeWithText("다시 시도").performClick()
        compose.runOnIdle { assertEquals(1, retries); online = true }
        compose.onNodeWithText("서버와 잠시 연결이 끊겼어요").assertIsDisplayed()
        compose.onNodeWithText("그대로 있어요", substring = true).assertIsDisplayed()
    }

    @Test fun bannerKeepsOldContentAndRetries() {
        var retries = 0
        compose.setContent { StyleMateTheme { ConnectionBanner(online = true, onRetry = { retries++ }) } }
        compose.onNodeWithText("이전에 불러온 내용을 보여주고 있어요.").assertIsDisplayed()
        compose.onNodeWithText("다시 시도").performClick()
        compose.runOnIdle { assertEquals(1, retries) }
    }

    @Test fun reconnectionRetriesOnceAndDoesNotRetryUnrelatedLaterErrors() {
        var online by mutableStateOf(false)
        var waiting by mutableStateOf(true)
        var retries = 0
        compose.setContent { RetryWhenOnline(waiting, online) { retries++ } }
        compose.runOnIdle { assertEquals(0, retries); online = true }
        compose.runOnIdle { assertEquals(1, retries); waiting = false }
        compose.runOnIdle { waiting = true }
        compose.runOnIdle { assertEquals(1, retries); waiting = false; online = false }
        compose.runOnIdle { online = true }
        compose.runOnIdle { waiting = true }
        compose.runOnIdle { assertEquals(1, retries); online = false }
        compose.runOnIdle { online = true }
        compose.runOnIdle { assertEquals(2, retries) }
    }
}
