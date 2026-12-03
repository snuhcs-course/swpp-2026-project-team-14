package com.swpp.stylemate

import androidx.compose.runtime.*
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.swpp.stylemate.ui.components.ErrorNotice
import com.swpp.stylemate.ui.theme.StyleMateTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test

class ErrorNoticeTest {
    @get:Rule val compose = createComposeRule()

    @Test fun errorIsAnnouncedAndRetryCannotBeRepeatedWhileBusy() {
        var retries = 0
        compose.setContent {
            var busy by remember { mutableStateOf(false) }
            StyleMateTheme {
                ErrorNotice("사진을 읽을 수 없어요.", onRetry = { retries++; busy = true }, retryEnabled = !busy)
            }
        }
        compose.onNodeWithText("사진을 읽을 수 없어요.").assertIsDisplayed()
        compose.onNode(SemanticsMatcher.expectValue(SemanticsProperties.LiveRegion, LiveRegionMode.Polite)).assertExists()
        compose.onNodeWithText("다시 시도").performClick().assertIsNotEnabled()
        compose.runOnIdle { assertEquals(1, retries) }
    }

    @Test fun errorWithoutRecoveryDoesNotOfferAnInertButton() {
        compose.setContent { StyleMateTheme { ErrorNotice("다른 사진을 골라 주세요.") } }
        compose.onNodeWithText("다른 사진을 골라 주세요.").assertIsDisplayed()
        compose.onNodeWithText("다시 시도").assertDoesNotExist()
    }
}
