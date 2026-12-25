package io.github.halilozel1903.pageflip

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.MutatorMutex
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import kotlin.math.abs
import kotlin.math.sign

/**
 * Creates and remembers a [PageFlipState]. The current page survives rotation, folding and process death.
 *
 * @param initialPage The page to open first.
 * @param pageCount How many pages the book has. It may change over time.
 */
@Composable
public fun rememberPageFlipState(initialPage: Int = 0, pageCount: () -> Int): PageFlipState {
    val state = rememberSaveable(saver = PageFlipState.Saver) { PageFlipState(initialPage, pageCount) }
    state.pageCountProvider = pageCount
    return state
}

/** Controls a [PageFlip] and says which pages are open. */
@Stable
public class PageFlipState(initialPage: Int = 0, pageCount: () -> Int) {

    internal var pageCountProvider: () -> Int by mutableStateOf(pageCount)
    private var page by mutableIntStateOf(initialPage)

    /** How far the leaf is: from 0 to 1 when turning forward, from 0 to -1 when turning back. */
    internal var offset by mutableFloatStateOf(0f)
        private set
    private var destination: Int? by mutableStateOf(null)

    internal var twoPages by mutableStateOf(false)
    internal var coverAlone by mutableStateOf(true)
    private val mutex = MutatorMutex()

    /** The number of pages in the book. */
    public val pageCount: Int get() = pageCountProvider()

    internal val spreads: Spreads get() = Spreads(pageCount, twoPages, coverAlone)

    /**
     * The page the reader is on. While two pages are open it is the one that was asked for, or the first of the
     * two after a turn, so the reader keeps their place when the device is folded to one page.
     */
    public val currentPage: Int get() = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))

    /** The one or two pages that are open. During a turn, these are the pages the turn started from. */
    public val visiblePages: List<Int> get() = spreads.pagesOf(spread)

    /** Whether two pages are open side by side. */
    public val isSpread: Boolean get() = twoPages

    /** Whether a leaf is moving. */
    public val isTurning: Boolean get() = offset != 0f

    /** Whether there is something after the open pages. */
    public val canTurnForward: Boolean get() = spread < spreads.count - 1

    /** Whether there is something before the open pages. */
    public val canTurnBack: Boolean get() = spread > 0

    internal val spread: Int get() = spreads.indexOf(currentPage)

    internal val turn: Turn
        get() {
            val here = spread
            val target = (destination ?: (here + sign(offset).toInt())).coerceIn(0, (spreads.count - 1).coerceAtLeast(0))
            return if (offset < 0f) Turn(target, here, 1f + offset) else Turn(here, target, offset)
        }

    /** Turns to the next page or spread. Does nothing on the last one. */
    public suspend fun turnForward(animationSpec: AnimationSpec<Float> = PageFlipDefaults.AnimationSpec) {
        animateToSpread({ it + 1 }, null, animationSpec)
    }

    /** Turns to the previous page or spread. Does nothing on the first one. */
    public suspend fun turnBack(animationSpec: AnimationSpec<Float> = PageFlipDefaults.AnimationSpec) {
        animateToSpread({ it - 1 }, null, animationSpec)
    }

    /** Opens [page] by turning a single leaf, however far away it is. */
    public suspend fun animateToPage(
        page: Int,
        animationSpec: AnimationSpec<Float> = PageFlipDefaults.AnimationSpec,
    ) {
        val target = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        animateToSpread({ spreads.indexOf(target) }, target, animationSpec)
    }

    /** Opens [page] without an animation. */
    public suspend fun snapToPage(page: Int) {
        mutex.mutate {
            reset()
            this.page = page.coerceIn(0, (pageCount - 1).coerceAtLeast(0))
        }
    }

    private suspend fun animateToSpread(target: (Int) -> Int, page: Int?, animationSpec: AnimationSpec<Float>) {
        mutex.mutate {
            settleNow()
            val spread = target(this.spread)
            if (spread !in 0 until spreads.count) return@mutate
            if (spread != this.spread) {
                destination = spread
                animate(0f, if (spread > this.spread) 1f else -1f, 0f, animationSpec) { value, _ -> offset = value }
                settleNow()
            }
            if (page != null) this.page = page
        }
    }

    /** Runs a drag. Another turn, or another drag, takes over from it. */
    internal suspend fun drag(block: suspend (dragBy: (Float) -> Unit) -> Unit) {
        mutex.mutate(MutatePriority.UserInput) {
            // Catch a leaf that is still falling, unless it is on its way to a distant page.
            if (destination != null) settleNow()
            block { delta ->
                val min = if (canTurnBack) -1f else 0f
                val max = if (canTurnForward) 1f else 0f
                offset = (offset + delta).coerceIn(min, max)
            }
        }
    }

    /** Lets go of the leaf with a [velocity] in turns per second. */
    internal suspend fun release(velocity: Float, animationSpec: AnimationSpec<Float>) {
        mutex.mutate {
            if (offset == 0f) return@mutate
            val direction = sign(offset)
            val target = if ((offset + velocity * FLING_SECONDS) * direction > 0.5f) direction else 0f
            animate(offset, target, velocity, animationSpec) { value, _ ->
                offset = if (direction > 0) value.coerceIn(0f, 1f) else value.coerceIn(-1f, 0f)
            }
            settleNow()
        }
    }

    /** Lands the leaf on the side that is closer to it. */
    private fun settleNow() {
        if (abs(offset) > 0.5f) {
            val turn = turn
            val spread = if (offset > 0f) turn.to else turn.from
            page = spreads.pagesOf(spread).firstOrNull() ?: page
        }
        reset()
    }

    private fun reset() {
        offset = 0f
        destination = null
    }

    public companion object {
        private const val FLING_SECONDS = 0.2f

        /** Saves the current page. */
        public val Saver: Saver<PageFlipState, Int> = Saver(
            save = { it.currentPage },
            restore = { page -> PageFlipState(page) { Int.MAX_VALUE } },
        )
    }
}

/** Defaults for [PageFlip]. */
public object PageFlipDefaults {
    /** A slow spring without bounce, like paper falling over. */
    public val AnimationSpec: AnimationSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 120f,
        visibilityThreshold = 0.002f,
    )
}
