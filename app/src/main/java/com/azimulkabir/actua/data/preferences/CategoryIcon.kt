package com.azimulkabir.actua.data.preferences

internal data class CategoryIcon(val source: String, val value: String) {
    override fun toString(): String = "$source:$value"

    companion object {
        fun parse(key: String): CategoryIcon? {
            val separator = key.indexOf(':')
            if (separator <= 0 || separator == key.lastIndex) return null
            val source = key.substring(0, separator)
            val value = key.substring(separator + 1)
            if (source.isBlank() || value.isBlank()) return null
            return CategoryIcon(source, value)
        }
    }
}

internal fun reservesCategoryIconSlot(icons: Map<String, String>, visibleIds: Sequence<String?>): Boolean =
    icons.isNotEmpty() && visibleIds.any { it in icons }

internal const val EMOJI_ICON_SOURCE = "emoji"
internal const val LUCIDE_ICON_SOURCE = "lucide"
private const val LUCIDE_TOKEN_PREFIX = "$LUCIDE_ICON_SOURCE:"

/**
 * What a stored icon key shows on this device: the emoji itself, `lucide:<name>` for a bundled Lucide
 * icon, or null for nothing. An Actuali `symbol:<name>` shows as the Lucide icon [symbolToLucide] pairs
 * with it, and nothing for a name it doesn't know. Lucide icons are a Supporter extra, so they show only while [isSupporter];
 * a lapsed supporter's stored choice is kept and shows again once the status returns.
 */
internal fun displayedIconToken(key: String?, isSupporter: Boolean, lucideNames: Set<String>): String? {
    val icon = key?.let(CategoryIcon::parse) ?: return null
    return when (icon.source) {
        EMOJI_ICON_SOURCE -> icon.value
        LUCIDE_ICON_SOURCE -> icon.takeIf { isSupporter && it.value in lucideNames }?.toString()
        SYMBOL_ICON_SOURCE -> symbolToLucide[icon.value]
            ?.takeIf { isSupporter && it in lucideNames }
            ?.let { "$LUCIDE_TOKEN_PREFIX$it" }
        else -> null
    }
}

/** The Lucide icon name in a displayed icon token, or null when the token is an emoji. */
internal fun lucideIconName(token: String?): String? =
    token?.takeIf { it.startsWith(LUCIDE_TOKEN_PREFIX) }?.substring(LUCIDE_TOKEN_PREFIX.length)?.substringBefore(COLOR_SEPARATOR)

private const val COLOR_SEPARATOR = '#'

/**
 * [token] drawn in the color called [colorKey]: `lucide:<name>#<color>`. An emoji has its own colors, so it stays as it
 * is. This is only for drawing; the stored and synced icon key never carries a color.
 */
internal fun coloredIconToken(token: String, colorKey: String?): String =
    if (colorKey == null || lucideIconName(token) == null) token else "$token$COLOR_SEPARATOR$colorKey"

/** The color's key in a displayed icon token, or null for the text color. */
internal fun iconTokenColorKey(token: String?): String? =
    token?.takeIf { it.startsWith(LUCIDE_TOKEN_PREFIX) && COLOR_SEPARATOR in it }?.substringAfter(COLOR_SEPARATOR)
