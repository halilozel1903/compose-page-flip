package io.github.halilozel1903.pageflip

/**
 * Groups the pages of a book into what is visible at once: single pages, or spreads of two.
 *
 * @property twoPages Whether two pages are visible side by side.
 * @property coverAlone Whether the first page has a spread of its own, like the cover of a printed book.
 */
internal data class Spreads(val pageCount: Int, val twoPages: Boolean, val coverAlone: Boolean) {

    private val shift: Int get() = if (coverAlone) 1 else 0

    val count: Int
        get() = when {
            pageCount <= 0 -> 0
            twoPages -> (pageCount + shift + 1) / 2
            else -> pageCount
        }

    fun indexOf(page: Int): Int = if (twoPages) (page + shift) / 2 else page

    /** The page on the first side (left in a left-to-right book), or `null` for an empty side. */
    fun firstOf(spread: Int): Int? = if (twoPages) (spread * 2 - shift).orNull() else null

    /** The page on the second side, or the only page when [twoPages] is off. */
    fun secondOf(spread: Int): Int? = if (twoPages) (spread * 2 - shift + 1).orNull() else spread.orNull()

    fun pagesOf(spread: Int): List<Int> = listOfNotNull(firstOf(spread), secondOf(spread))

    private fun Int.orNull(): Int? = takeIf { it in 0 until pageCount }
}

/** A leaf on its way from one spread to a later one. Turning back is the same leaf, played in reverse. */
internal data class Turn(val from: Int, val to: Int, val progress: Float)

/** How to draw one page during a [Turn]. Angles are for a left-to-right book. */
internal data class PagePose(
    /** On the second side (right in a left-to-right book). */
    val onSecondSide: Boolean,
    /** Rotation around the spine in degrees. */
    val rotation: Float,
    /** The page belongs to the leaf that is moving, so it is drawn over the others. */
    val isLeaf: Boolean,
    /** From 0 (fully lit) to 1 (edge-on). */
    val shade: Float,
)

/** Returns how to draw [page], or `null` when it isn't visible at this point of the turn. */
internal fun Spreads.poseOf(page: Int, turn: Turn): PagePose? {
    val (from, to, progress) = turn
    val angle = 180f * progress
    val lifted = 1f - kotlin.math.abs(1f - 2f * progress) // 0 at rest, 1 when the leaf stands up

    if (!twoPages) {
        return when {
            from == to || progress <= 0f -> PagePose(true, 0f, false, 0f).takeIf { page == from }
            progress >= 1f -> PagePose(true, 0f, false, 0f).takeIf { page == to }
            // With one page there is no left side to land on, so the leaf leaves once it stands up.
            page == from -> PagePose(true, -90f * progress, isLeaf = true, shade = progress * 0.5f)
            page == to -> PagePose(true, 0f, isLeaf = false, shade = (1f - progress) * 0.5f)
            else -> null
        }
    }

    if (from == to || progress <= 0f || progress >= 1f) {
        val spread = if (progress >= 1f) to else from
        return when (page) {
            firstOf(spread) -> PagePose(false, 0f, false, 0f)
            secondOf(spread) -> PagePose(true, 0f, false, 0f)
            else -> null
        }
    }
    return when (page) {
        firstOf(from) -> PagePose(false, 0f, isLeaf = false, shade = if (progress > 0.5f) lifted * 0.5f else 0f)
        secondOf(to) -> PagePose(true, 0f, isLeaf = false, shade = if (progress < 0.5f) lifted * 0.5f else 0f)
        secondOf(from) -> PagePose(true, -angle, isLeaf = true, shade = lifted * 0.6f).takeIf { angle < 90f }
        firstOf(to) -> PagePose(false, 180f - angle, isLeaf = true, shade = lifted * 0.6f).takeIf { angle >= 90f }
        else -> null
    }
}
