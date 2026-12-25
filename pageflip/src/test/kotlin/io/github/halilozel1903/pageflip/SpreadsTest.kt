package io.github.halilozel1903.pageflip

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SpreadsTest {
    private val book = Spreads(pageCount = 6, twoPages = true, coverAlone = true)

    @Test
    fun `the cover opens alone on the second side`() {
        assertEquals(listOf(listOf(0), listOf(1, 2), listOf(3, 4), listOf(5)), (0 until book.count).map(book::pagesOf))
        assertNull(book.firstOf(0))
        assertEquals(0, book.secondOf(0))
        assertEquals(5, book.firstOf(3))
        assertNull(book.secondOf(3))
    }

    @Test
    fun `without a cover pages pair up from the start`() {
        val spreads = book.copy(coverAlone = false)
        assertEquals(listOf(listOf(0, 1), listOf(2, 3), listOf(4, 5)), (0 until spreads.count).map(spreads::pagesOf))
    }

    @Test
    fun `every page is in the spread it maps to`() {
        for (count in 0..9) for (two in listOf(true, false)) for (cover in listOf(true, false)) {
            val spreads = Spreads(count, two, cover)
            assertEquals((0 until count).toList(), (0 until spreads.count).flatMap(spreads::pagesOf))
            for (page in 0 until count) assertTrue(page in spreads.pagesOf(spreads.indexOf(page)))
        }
    }

    @Test
    fun `at rest only the open pages are drawn, flat`() {
        val visible = (0 until 6).filter { book.poseOf(it, Turn(1, 1, 0f)) != null }
        assertEquals(listOf(1, 2), visible)
        assertEquals(0f, book.poseOf(2, Turn(1, 1, 0f))?.rotation)
    }

    @Test
    fun `the leaf shows its front until it stands up and its back afterwards`() {
        val early = Turn(1, 2, 0.25f)
        assertEquals(-45f, assertNotNull(book.poseOf(2, early)).rotation)
        assertTrue(assertNotNull(book.poseOf(2, early)).isLeaf)
        assertNull(book.poseOf(3, early))
        assertEquals(0f, assertNotNull(book.poseOf(1, early)).rotation)
        assertEquals(0f, assertNotNull(book.poseOf(4, early)).rotation)

        val late = Turn(1, 2, 0.75f)
        assertNull(book.poseOf(2, late))
        assertEquals(45f, assertNotNull(book.poseOf(3, late)).rotation)
    }

    @Test
    fun `a finished turn looks like the next spread at rest`() {
        for (page in 0 until 6) assertEquals(book.poseOf(page, Turn(2, 2, 0f)), book.poseOf(page, Turn(1, 2, 1f)))
    }

    @Test
    fun `a single page lifts off the one below`() {
        val phone = book.copy(twoPages = false)
        assertEquals(6, phone.count)
        assertEquals(-45f, assertNotNull(phone.poseOf(2, Turn(2, 3, 0.5f))).rotation)
        assertEquals(0f, assertNotNull(phone.poseOf(3, Turn(2, 3, 0.5f))).rotation)
        assertNull(phone.poseOf(4, Turn(2, 3, 0.5f)))
    }
}
