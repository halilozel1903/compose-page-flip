package io.github.halilozel1903.pageflip

import androidx.compose.animation.core.AnimationSpec
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.DraggableState
import androidx.compose.foundation.gestures.DragScope
import androidx.compose.foundation.MutatePriority
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.semantics.pageLeft
import androidx.compose.ui.semantics.pageRight
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** When a [PageFlip] shows two pages side by side. */
public enum class PageFlipLayout {
    /**
     * Two pages when a vertical fold crosses the book, or when the book is at least 600 dp wide and wider than
     * it is high. One page otherwise.
     */
    Auto,

    /** Always one page. */
    SinglePage,

    /** Always two pages. */
    TwoPages,
}

/**
 * A book whose pages turn around the spine.
 *
 * On a phone, or on the cover display of a foldable, it shows one page. Unfolded, it shows a spread of two with
 * the spine exactly on the fold, and nothing is laid out under a hinge that hides part of the display. The reader
 * keeps their page when the layout changes.
 *
 * Pages turn when the reader drags or taps the sides, and from code with [PageFlipState.turnForward],
 * [PageFlipState.turnBack] and [PageFlipState.animateToPage]. In a right-to-left layout the book opens from the
 * other side.
 *
 * Each page fills its half and should draw its own opaque background. Pages next to the open ones are composed
 * ahead of time, and what they remember with `rememberSaveable` is kept for the whole book.
 *
 * @param state The open page. See [rememberPageFlipState].
 * @param layout When to show two pages.
 * @param coverAlone In a spread, whether the first page opens alone on the second side, like a cover.
 * @param gutter Extra space on both sides of the spine while two pages are open.
 * @param turnOnTap Whether a tap on the outer third of the book turns the page. Taps that a page handles itself
 * don't turn it.
 * @param animationSpec How a leaf falls after a drag or tap.
 * @param pageContent Draws the page with the given index, starting at 0.
 */
@Composable
public fun PageFlip(
    state: PageFlipState,
    modifier: Modifier = Modifier,
    layout: PageFlipLayout = PageFlipLayout.Auto,
    coverAlone: Boolean = true,
    gutter: Dp = 0.dp,
    turnOnTap: Boolean = true,
    animationSpec: AnimationSpec<Float> = PageFlipDefaults.AnimationSpec,
    pageContent: @Composable (page: Int) -> Unit,
) {
    val fold = rememberVerticalFold()
    var left by remember { mutableStateOf(0f) }
    val scope = rememberCoroutineScope()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val stateHolder = rememberSaveableStateHolder()

    BoxWithConstraints(modifier.clipToBounds().onGloballyPositioned { left = it.positionInWindow().x }) {
        val width = constraints.maxWidth
        val height = constraints.maxHeight
        val density = LocalDensity.current
        val foldHere = fold?.let { (it.first - left).roundToInt()..(it.last - left).roundToInt() }
            ?.takeIf { it.first > 0 && it.last < width }
        val twoPages = when (layout) {
            PageFlipLayout.Auto -> foldHere != null || (width > height && maxWidth >= 600.dp)
            PageFlipLayout.SinglePage -> false
            PageFlipLayout.TwoPages -> true
        }
        val gutterPx = with(density) { gutter.roundToPx() }
        val spine = (foldHere ?: (width / 2..width / 2)).let { it.first - gutterPx..it.last + gutterPx }

        // Applied before the pages are composed, so the first frame already has the right layout.
        if (state.twoPages != twoPages) state.twoPages = twoPages
        if (state.coverAlone != coverAlone) state.coverAlone = coverAlone

        val leafWidth = if (twoPages) (width - spine.last).coerceAtLeast(1) else width.coerceAtLeast(1)
        val direction = if (isRtl) 1f else -1f
        val travel = if (twoPages) leafWidth * 2f else leafWidth.toFloat()
        val dragState = remember(state) { FlipDragState(state) }
        SideEffect { dragState.turnsPerPixel = direction / travel }

        val composedPages by remember(state) {
            derivedStateOf {
                val turn = state.turn
                val spreads = state.spreads
                val near = (turn.from - 1..turn.from + 1) + (turn.to - 1..turn.to + 1)
                near.distinct().flatMap(spreads::pagesOf).distinct().sorted()
            }
        }

        Layout(
            modifier = Modifier
                .semantics {
                    val forward = { state.canTurnForward.also { if (it) scope.launch { state.turnForward(animationSpec) } } }
                    val back = { state.canTurnBack.also { if (it) scope.launch { state.turnBack(animationSpec) } } }
                    pageRight { if (isRtl) back() else forward() }
                    pageLeft { if (isRtl) forward() else back() }
                }
                .then(
                    if (!turnOnTap) Modifier else Modifier.pointerInput(state, isRtl, animationSpec) {
                        detectTapGestures { tap ->
                            val onLeft = tap.x < size.width / 3f
                            val onRight = tap.x > size.width * 2f / 3f
                            if (onLeft || onRight) {
                                scope.launch {
                                    if (onRight != isRtl) state.turnForward(animationSpec) else state.turnBack(animationSpec)
                                }
                            }
                        }
                    },
                )
                .draggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    onDragStopped = { velocity -> state.release(velocity * direction / travel, animationSpec) },
                ),
            content = {
                composedPages.forEach { page ->
                    key(page) {
                        Box(
                            Modifier.layoutId(page).pageShade(state, page, isRtl),
                            propagateMinConstraints = true,
                        ) {
                            stateHolder.SaveableStateProvider(page) { pageContent(page) }
                        }
                    }
                }
            },
        ) { measurables, _ ->
            val firstWidth = if (twoPages) spine.first.coerceAtLeast(0) else width
            val secondWidth = if (twoPages) (width - spine.last).coerceAtLeast(0) else width
            // The physical left side holds the first page, or the second one in a right-to-left book.
            val spreads = Spreads(state.pageCount, twoPages, coverAlone)
            val pages = measurables.map { it.layoutId as Int }
            val placeables = measurables.mapIndexed { index, measurable ->
                val onSecond = !twoPages || spreads.secondOf(spreads.indexOf(pages[index])) == pages[index]
                val onRight = onSecond != isRtl
                measurable.measure(Constraints.fixed(if (onRight) secondWidth else firstWidth, height))
            }
            layout(width, height) {
                val turn = state.turn
                placeables.forEachIndexed { index, placeable ->
                    val pose = spreads.poseOf(pages[index], turn) ?: return@forEachIndexed
                    val onRight = pose.onSecondSide != isRtl
                    placeable.placeWithLayer(
                        x = if (twoPages && onRight) spine.last else 0,
                        y = 0,
                        zIndex = if (pose.isLeaf) 1f else 0f,
                    ) {
                        rotationY = if (isRtl) -pose.rotation else pose.rotation
                        // Around the middle of the spine, which may be outside of the page.
                        val gap = (spine.last - spine.first) / 2f / size.width.coerceAtLeast(1f)
                        val overhang = if (twoPages) gap else 0f
                        transformOrigin = TransformOrigin(if (onRight) -overhang else 1f + overhang, 0.5f)
                        // One unit is 72 pixels. A fixed distance would blow up the leaf on large or dense screens,
                        // so the camera stays a fixed number of page widths away.
                        cameraDistance = CameraPageWidths * size.width / 72f
                        clip = true
                    }
                }
            }
        }
    }
}

/** Darkens a page while it is lifted or covered, and always a little next to the spine of a spread. */
private fun Modifier.pageShade(state: PageFlipState, page: Int, isRtl: Boolean): Modifier = drawWithContent {
    drawContent()
    val pose = state.spreads.poseOf(page, state.turn) ?: return@drawWithContent
    val spineOnLeft = pose.onSecondSide != isRtl
    if (state.twoPages) {
        val spine = Brush.horizontalGradient(
            0f to Color.Black.copy(alpha = 0.20f),
            0.05f to Color.Black.copy(alpha = 0.06f),
            0.16f to Color.Transparent,
            startX = if (spineOnLeft) 0f else size.width,
            endX = if (spineOnLeft) size.width else 0f,
        )
        drawRect(spine)
    }
    if (pose.shade > 0f) {
        val far = if (pose.isLeaf) pose.shade * 0.55f else 0f
        drawRect(
            Brush.horizontalGradient(
                listOf(Color.Black.copy(alpha = pose.shade), Color.Black.copy(alpha = far)),
                startX = if (spineOnLeft) 0f else size.width,
                endX = if (spineOnLeft) size.width else 0f,
            ),
        )
    }
}

private class FlipDragState(private val state: PageFlipState) : DraggableState {
    var turnsPerPixel = 0f

    override suspend fun drag(dragPriority: MutatePriority, block: suspend DragScope.() -> Unit) {
        state.drag { dragBy ->
            object : DragScope {
                override fun dragBy(pixels: Float) = dragBy(pixels * turnsPerPixel)
            }.block()
        }
    }

    override fun dispatchRawDelta(delta: Float) = Unit
}

/** How far the camera is from the book, in page widths: about how far a reader holds one. */
private const val CameraPageWidths = 6f
