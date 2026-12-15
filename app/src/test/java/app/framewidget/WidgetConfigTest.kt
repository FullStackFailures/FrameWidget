package app.framewidget

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetConfigTest {
    @Test
    fun intervalIsClampedToSupportedBounds() {
        assertEquals(WidgetConfig.MIN_INTERVAL_SECONDS, WidgetConfig.normalizeIntervalSeconds(Long.MIN_VALUE))
        assertEquals(WidgetConfig.MAX_INTERVAL_SECONDS, WidgetConfig.normalizeIntervalSeconds(Long.MAX_VALUE))
        assertEquals(60L, WidgetConfig.normalizeIntervalSeconds(60L))
    }

    @Test
    fun frameStylesAreUniqueAndNonEmpty() {
        assertEquals(8, WidgetConfig.frameNames.size)
        assertEquals(WidgetConfig.frameNames.size, WidgetConfig.frameNames.distinct().size)
        assertTrue(WidgetConfig.frameNames.all { it.isNotBlank() })
    }

    @Test
    fun invalidFrameUsesRoundedFallback() {
        assertEquals("Rounded", WidgetConfig.normalizeFrame(null))
        assertEquals("Rounded", WidgetConfig.normalizeFrame(""))
        assertEquals("Rounded", WidgetConfig.normalizeFrame("unknown"))
        assertEquals("Circle", WidgetConfig.normalizeFrame("Circle"))
    }
}
