package com.hiaashuu.yootube

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class NavAndAspectTest {
    @Test
    fun fullscreenScalesFitZoomAndStretch() {

        val fit = fullscreenScale(0f, 1f, 3.1605f)
        assertEquals(1f, fit.width, 0.001f)
        assertEquals(1f, fit.height, 0.001f)

        val zoom = fullscreenScale(1f, 1f, 3.1605f)
        assertEquals(3.1605f, zoom.width, 0.001f)
        assertEquals(3.1605f, zoom.height, 0.001f)

        val fill = fullscreenScale(2f, 1f, 3.1605f)
        assertEquals(1f, fill.width, 0.001f)
        assertEquals(3.1605f, fill.height, 0.001f)

        val half = fullscreenScale(1.5f, 1f, 3.1605f)
        assertEquals(2.08025f, half.width, 0.001f)
        assertEquals(3.1605f, half.height, 0.001f)

        val tallFill = fullscreenScale(2f, 1.7777f, 1f)
        assertEquals(1.7777f, tallFill.width, 0.001f)
        assertEquals(1f, tallFill.height, 0.001f)
    }

    @Test
    fun navHidesOnDownwardScrollAndShowsOnUpwardScroll() {
        val nav = NavAutoHide(hideAfter = 24f, showAfter = 12f)
        assertFalse(nav.onScroll(-10f))
        assertFalse(nav.onScroll(-10f))
        assertTrue(nav.onScroll(-10f))
        assertTrue(nav.onScroll(5f))
        assertFalse(nav.onScroll(10f))
        assertFalse(nav.onScroll(-20f))
        assertFalse(nav.onScroll(10f))
        assertTrue(nav.onScroll(-25f))
        nav.reset()
        assertFalse(nav.onScroll(-10f))
    }
}
