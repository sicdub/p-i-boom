package com.sicdub.piboom.ui.icons

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.EmojiEvents
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MailOutline
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Pets
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Storefront
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import com.sicdub.piboom.model.Bookmarklet

data class BookmarkletIconOption(
    val key: String,
    val label: String,
    val vector: ImageVector
)

data class PaletteColorOption(
    val key: String,
    val label: String,
    val hex: String,
    val color: Color
)

data class ResolvedBadgeColors(
    val container: Color,
    val content: Color
)

object BookmarkletIconCatalog {
    val icons: List<BookmarkletIconOption> = listOf(
        BookmarkletIconOption("star", "Quest", Icons.Outlined.StarOutline),
        BookmarkletIconOption("pets", "Stall", Icons.Outlined.Pets),
        BookmarkletIconOption("bolt", "Aktion", Icons.Outlined.Bolt),
        BookmarkletIconOption("favorite", "Vet", Icons.Outlined.FavoriteBorder),
        BookmarkletIconOption("visibility", "Adult", Icons.Outlined.Visibility),
        BookmarkletIconOption("trophy", "Contest", Icons.Outlined.EmojiEvents),
        BookmarkletIconOption("savings", "PG / BP", Icons.Outlined.Savings),
        BookmarkletIconOption("games", "Spiele", Icons.Outlined.SportsEsports),
        BookmarkletIconOption("build", "Haushalt", Icons.Outlined.Build),
        BookmarkletIconOption("checklist", "Massen", Icons.Outlined.Checklist),
        BookmarkletIconOption("sparkle", "Items", Icons.Outlined.AutoAwesome),
        BookmarkletIconOption("palette", "Gene", Icons.Outlined.Palette),
        BookmarkletIconOption("mail", "Mail", Icons.Outlined.MailOutline),
        BookmarkletIconOption("forum", "Forum", Icons.Outlined.Forum),
        BookmarkletIconOption("store", "Markt", Icons.Outlined.Storefront),
        BookmarkletIconOption("search", "Suche", Icons.Outlined.Search),
        BookmarkletIconOption("schedule", "Zyklus", Icons.Outlined.Schedule),
        BookmarkletIconOption("home", "Home", Icons.Outlined.Home)
    )

    // Vivid, punchy Rainbow quick palette
    val rainbowPalette: List<PaletteColorOption> = listOf(
        PaletteColorOption("rainbow_red", "Rot", "#EF233C", Color(0xFFEF233C)),
        PaletteColorOption("rainbow_orange", "Orange", "#FF6B00", Color(0xFFFF6B00)),
        PaletteColorOption("rainbow_yellow", "Sonnengelb", "#FFD60A", Color(0xFFFFD60A)),
        PaletteColorOption("rainbow_lime", "Smaragd", "#16A34A", Color(0xFF16A34A)),
        PaletteColorOption("rainbow_cyan", "Cyan", "#00B4D8", Color(0xFF00B4D8)),
        PaletteColorOption("rainbow_blue", "Royalblau", "#2563EB", Color(0xFF2563EB)),
        PaletteColorOption("rainbow_violet", "Violett", "#7C3AED", Color(0xFF7C3AED)),
        PaletteColorOption("rainbow_magenta", "Magenta", "#EC4899", Color(0xFFEC4899))
    )

    // Fresh Pastel Rainbow quick palette
    val pastelRainbowPalette: List<PaletteColorOption> = listOf(
        PaletteColorOption("pastel_coral", "Pastellrot", "#FF9AA2", Color(0xFFFF9AA2)),
        PaletteColorOption("pastel_peach", "Pfirsich", "#FFB7B2", Color(0xFFFFB7B2)),
        PaletteColorOption("pastel_butter", "Vanille", "#FFEA9F", Color(0xFFFFEA9F)),
        PaletteColorOption("pastel_mint", "Minze", "#A8E6CF", Color(0xFFA8E6CF)),
        PaletteColorOption("pastel_sky", "Himmel", "#9BF6FF", Color(0xFF9BF6FF)),
        PaletteColorOption("pastel_periwinkle", "Fliederblau", "#A0C4FF", Color(0xFFA0C4FF)),
        PaletteColorOption("pastel_lavender", "Lavendel", "#CDB4DB", Color(0xFFCDB4DB)),
        PaletteColorOption("pastel_pink", "Rosa", "#FFC8DD", Color(0xFFFFC8DD))
    )

    private val legacyHexMap: Map<String, String> = mapOf(
        "blue" to "#2563EB",
        "emerald" to "#16A34A",
        "amber" to "#F59E0B",
        "rose" to "#EC4899",
        "violet" to "#7C3AED",
        "teal" to "#0D9488",
        "coral" to "#FF6B00",
        "slate" to "#475569"
    )

    fun iconFor(key: String): ImageVector =
        icons.find { it.key == key }?.vector ?: Icons.Outlined.Link

    fun parseHexColor(hex: String?): Color? {
        if (hex.isNullOrBlank()) return null
        val clean = hex.trim().removePrefix("#")
        if (clean.length != 6) return null
        val rgb = clean.toLongOrNull(16) ?: return null
        return Color((0xFF000000L or rgb).toInt())
    }

    fun toHexString(color: Color): String {
        val argb = color.toArgb() and 0x00FFFFFF
        return String.format("#%06X", argb)
    }

    fun resolveBaseColor(colorKey: String, customColorHex: String?): Color {
        parseHexColor(customColorHex)?.let { return it }
        (rainbowPalette + pastelRainbowPalette).find { it.key == colorKey }?.let { return it.color }
        legacyHexMap[colorKey]?.let { parseHexColor(it) }?.let { return it }
        return Color(0xFF2563EB)
    }

    fun resolveBadgeColors(bookmarklet: Bookmarklet, @Suppress("UNUSED_PARAMETER") isDarkTheme: Boolean): ResolvedBadgeColors {
        val bg = resolveBaseColor(bookmarklet.colorKey, bookmarklet.customColorHex)
        val fg = contrastContentColor(bg)
        return ResolvedBadgeColors(container = bg, content = fg)
    }

    fun contrastContentColor(background: Color): Color {
        return if (background.luminance() > 0.42f) {
            Color(0xFF111827)
        } else {
            Color(0xFFFFFFFF)
        }
    }
}
