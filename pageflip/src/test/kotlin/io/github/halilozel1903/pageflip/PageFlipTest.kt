package io.github.halilozel1903.pageflip

import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.LayoutDirection
import androidx.window.layout.FoldingFeature
import androidx.window.testing.layout.FoldingFeature
import androidx.window.testing.layout.TestWindowLayoutInfo
import androidx.window.testing.layout.WindowLayoutInfoPublisherRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], qualifiers = "w400dp-h800dp-mdpi")
class PageFlipTest {
    @get:Rule val compose = createAndroidComposeRule<ComponentActivity>()
    @get:Rule val windowInfo = WindowLayoutInfoPublisherRule()

    private lateinit var state: PageFlipState

    private fun setBook(
        layout: PageFlipLayout = PageFlipLayout.Auto,
        direction: LayoutDirection = LayoutDirection.Ltr,
        initialPage: Int = 0,
    ) = compose.setContent {
        CompositionLocalProvider(LocalLayoutDirection provides direction) {
            state = rememberPageFlipState(initialPage) { 6 }
            PageFlip(state, Modifier.testTag("book"), layout = layout) { page ->
                Box(Modifier.fillMaxSize().testTag("page $page"))
            }
        }
    }

    private fun swipe(left: Boolean) {
        compose.onNodeWithTag("book").performTouchInput { if (left) swipeLeft() else swipeRight() }
        compose.waitForIdle()
    }

    @Test
    fun `swiping turns one page at a time and stops at the ends`() {
        setBook()
        compose.waitForIdle()
        swipe(left = false)
        assertEquals(0, state.currentPage)
        swipe(left = true)
        assertEquals(listOf(1), state.visiblePages)
        repeat(10) { swipe(left = true) }
        assertEquals(5, state.currentPage)
        swipe(left = false)
        assertEquals(4, state.currentPage)
    }

    @Test
    fun `two pages sit side by side and turn together`() {
        setBook(PageFlipLayout.TwoPages, initialPage = 2)
        compose.waitForIdle()
        assertEquals(listOf(1, 2), state.visiblePages)
        val first = compose.onNodeWithTag("page 1").getUnclippedBoundsInRoot()
        val second = compose.onNodeWithTag("page 2").getUnclippedBoundsInRoot()
        assertEquals(first.right, second.left)
        swipe(left = true)
        assertEquals(listOf(3, 4), state.visiblePages)
        compose.onNodeWithTag("page 3").getUnclippedBoundsInRoot()
    }

    @Test
    fun `right to left books open from the other side`() {
        setBook(PageFlipLayout.TwoPages, LayoutDirection.Rtl, initialPage = 1)
        compose.waitForIdle()
        val first = compose.onNodeWithTag("page 1").getUnclippedBoundsInRoot()
        val second = compose.onNodeWithTag("page 2").getUnclippedBoundsInRoot()
        assertEquals(second.right, first.left)
        swipe(left = false)
        assertEquals(listOf(3, 4), state.visiblePages)
    }

    @Test
    fun `unfolding opens a spread at the fold and folding keeps the page`() {
        setBook(initialPage = 3)
        compose.waitForIdle()
        assertEquals(listOf(3), state.visiblePages)

        val fold = FoldingFeature(
            activity = compose.activity,
            state = FoldingFeature.State.FLAT,
            orientation = FoldingFeature.Orientation.VERTICAL,
            size = 20,
        )
        windowInfo.overrideWindowLayoutInfo(TestWindowLayoutInfo(listOf(fold)))
        compose.waitForIdle()
        assertTrue(state.isSpread)
        assertEquals(listOf(3, 4), state.visiblePages)
        val left = compose.onNodeWithTag("page 3").getUnclippedBoundsInRoot()
        val right = compose.onNodeWithTag("page 4").getUnclippedBoundsInRoot()
        assertEquals(fold.bounds.left.toFloat(), left.right.value)
        assertEquals(fold.bounds.right.toFloat(), right.left.value)

        windowInfo.overrideWindowLayoutInfo(TestWindowLayoutInfo(emptyList()))
        compose.waitForIdle()
        assertEquals(listOf(3), state.visiblePages)
    }

    @Test
    fun `tapping the sides turns the page`() {
        setBook(initialPage = 2)
        compose.waitForIdle()
        compose.onNodeWithTag("book").performTouchInput { click(Offset(width * 0.9f, centerY)) }
        compose.waitForIdle()
        assertEquals(3, state.currentPage)
        compose.onNodeWithTag("book").performTouchInput { click(center) }
        compose.waitForIdle()
        assertEquals(3, state.currentPage)
        compose.onNodeWithTag("book").performTouchInput { click(Offset(width * 0.1f, centerY)) }
        compose.waitForIdle()
        assertEquals(2, state.currentPage)
    }

    @Test
    fun `the page survives recreation`() {
        val tester = StateRestorationTester(compose)
        tester.setContent {
            state = rememberPageFlipState { 6 }
            PageFlip(state, Modifier.testTag("book")) { Box(Modifier.fillMaxSize()) }
        }
        swipe(left = true)
        swipe(left = true)
        assertEquals(2, state.currentPage)
        tester.emulateSavedInstanceStateRestore()
        compose.waitForIdle()
        assertEquals(2, state.currentPage)
        assertEquals(6, state.pageCount)
    }
}
