// AI-generated with Claude Code, 2026-12-27
package com.swpp.stylemate.home

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createComposeRule
import com.swpp.stylemate.data.recommendation.Outfit
import com.swpp.stylemate.data.recommendation.OutfitGarment
import com.swpp.stylemate.ui.home.CodiBookScreen
import com.swpp.stylemate.ui.home.CodiBookState
import com.swpp.stylemate.ui.home.HomeScreen
import com.swpp.stylemate.ui.home.HomeState
import com.swpp.stylemate.ui.theme.StyleMateTheme
import org.junit.Rule
import org.junit.Test

/** The outfit list changes while the pager is moving: v0.2.6 ended with IndexOutOfBoundsException here. */
class PagerListChangeTest {
    @get:Rule val compose = createComposeRule()

    private fun outfits(prefix: String, count: Int) = (1..count).map {
        Outfit("$prefix$it", "$prefix-key$it", 78, listOf(
            OutfitGarment("t$prefix$it", "top", "상의 $prefix$it", "", ""),
            OutfitGarment("b$prefix$it", "bottom", "하의 $prefix$it", "", "")),
            emptyList(), true, "코디 $prefix$it", null, "")
    }

    private var home by mutableStateOf(HomeState())
    private var book by mutableStateOf(CodiBookState())

    private fun showHome(initial: List<Outfit>) {
        home = HomeState(outfits = initial)
        compose.setContent { StyleMateTheme { Box(Modifier.fillMaxSize().testTag("screen")) {
            HomeScreen(home, onRefresh = {}, onLike = {}, onDislike = {}, onSave = {}, onSetupProfile = {},
                onOpenWardrobe = {}, onMessageShown = {}, onSelect = { home = home.copy(index = it) },
                photo = { item, m -> Box(m) { Text(item.name) } })
        } } }
    }

    private fun showBook(initial: List<Outfit>) {
        book = CodiBookState(outfits = initial)
        compose.setContent { StyleMateTheme { Box(Modifier.fillMaxSize().testTag("screen")) {
            CodiBookScreen(book, {}, {}, photo = { item, m -> Box(m) { Text(item.name) } })
        } } }
    }

    /** Changes the list at several points of a drag, so it lands between the pager's own scroll updates. */
    private fun changeWhileDragging(page: String, change: () -> Unit) {
        compose.onNodeWithContentDescription(page).performTouchInput {
            down(center)
            moveBy(androidx.compose.ui.geometry.Offset(-width * .3f, 0f))
        }
        compose.runOnUiThread(change)
        compose.onNodeWithTag("screen").performTouchInput {
            moveBy(androidx.compose.ui.geometry.Offset(-width * .1f, 0f))
            up()
        }
        compose.waitForIdle()
    }

    @Test fun homeSurvivesMoreOutfitsArrivingDuringASwipe() {
        showHome(outfits("a", 2))
        changeWhileDragging("코디 1 / 2") { home = home.copy(outfits = outfits("b", 3), index = 0) }
        compose.onAllNodesWithContentDescription("코디 3 선택").assertCountEquals(1)
    }

    @Test fun homeSurvivesFewerOutfitsArrivingOnTheLastPage() {
        showHome(outfits("a", 3))
        compose.onNodeWithContentDescription("코디 3 선택").performClick()
        compose.waitForIdle()
        changeWhileDragging("코디 3 / 3") { home = home.copy(outfits = outfits("b", 1), index = 0) }
        compose.onNodeWithText("상의 b1").assertExists()
        compose.onNodeWithText("상의 a3").assertDoesNotExist()
    }

    @Test fun homeSurvivesTheListEmptyingAndFillingAgain() {
        showHome(outfits("a", 3))
        compose.onNodeWithContentDescription("코디 3 선택").performClick()
        compose.runOnIdle { home = home.copy(outfits = emptyList(), index = 0, loading = true) }
        compose.runOnIdle { home = home.copy(outfits = outfits("b", 3), index = 0, loading = false) }
        compose.onNodeWithText("상의 b1").assertExists()
    }

    @Test fun codiBookSurvivesANewSavedOutfitDuringASwipe() {
        showBook(outfits("a", 2))
        changeWhileDragging("저장한 코디 1 / 2") { book = book.copy(outfits = outfits("b", 1) + outfits("a", 5)) }
        compose.onNodeWithText("저장한 코디 6개").assertExists()
    }

    @Test fun codiBookSurvivesRemovingTheLastOutfitWhileItIsShown() {
        showBook(outfits("a", 3))
        repeat(2) { compose.onNodeWithContentDescription("다음 코디").performClick(); compose.waitForIdle() }
        compose.onNodeWithText("3 / 3").assertExists()
        changeWhileDragging("저장한 코디 3 / 3") { book = book.copy(outfits = outfits("a", 2)) }
        compose.onNodeWithText("2 / 2").assertExists()
        compose.onNodeWithText("상의 a3").assertDoesNotExist()
    }
}
