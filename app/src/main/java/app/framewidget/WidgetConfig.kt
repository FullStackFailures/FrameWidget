package app.framewidget

/**
 * Pure Kotlin rules shared by preferences, the Android UI and rendering.
 * Kept free of Android dependencies so the policy can be covered by JVM tests.
 */
object WidgetConfig {
    const val MIN_INTERVAL_SECONDS = 3L
    const val MAX_INTERVAL_SECONDS = 7L * 24L * 60L * 60L
    const val DEFAULT_INTERVAL_SECONDS = 30L

    val frameNames = listOf(
        "Rounded",
        "Squircle",
        "Circle",
        "Arch",
        "Polaroid",
        "Flower",
        "Heart",
        "Star"
    )

    fun normalizeIntervalSeconds(value: Long): Long =
        value.coerceIn(MIN_INTERVAL_SECONDS, MAX_INTERVAL_SECONDS)

    fun normalizeFrame(value: String?): String =
        value?.takeIf { it in frameNames } ?: frameNames.first()
}
