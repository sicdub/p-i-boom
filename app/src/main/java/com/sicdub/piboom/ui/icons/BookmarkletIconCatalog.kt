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
import androidx.compose.ui.graphics.vector.ImageVector

data class BookmarkletIconOption(
    val key: String,
    val label: String,
    val vector: ImageVector
)

data class BadgeColorSpec(
    val key: String,
    val label: String,
    val lightContainer: Color,
    val lightContent: Color,
    val darkContainer: Color,
    val darkContent: Color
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

    val badgeColors: List<BadgeColorSpec> = listOf(
        BadgeColorSpec(
            key = "blue",
            label = "Blau",
            lightContainer = Color(0xFFDBEAFE),
            lightContent = Color(0xFF1D4ED8),
            darkContainer = Color(0xFF1E3A8A),
            darkContent = Color(0xFFBFDBFE)
        ),
        BadgeColorSpec(
            key = "emerald",
            label = "Grün",
            lightContainer = Color(0xFFD1FAE5),
            lightContent = Color(0xFF047857),
            darkContainer = Color(0xFF064E3B),
            darkContent = Color(0xFFA7F3D0)
        ),
        BadgeColorSpec(
            key = "amber",
            label = "Gold",
            lightContainer = Color(0xFFFEF3C7),
            lightContent = Color(0xFFB45309),
            darkContainer = Color(0xFF78350F),
            darkContent = Color(0xFFFDE68A)
        ),
        BadgeColorSpec(
            key = "rose",
            label = "Rose",
            lightContainer = Color(0xFFFCE7F3),
            lightContent = Color(0xFFBE185D),
            darkContainer = Color(0xFF831843),
            darkContent = Color(0xFFFBCFE8)
        ),
        BadgeColorSpec(
            key = "violet",
            label = "Violett",
            lightContainer = Color(0xFFEDE9FE),
            lightContent = Color(0xFF6D28D9),
            darkContainer = Color(0xFF4C1D95),
            darkContent = Color(0xFFDDD6FE)
        ),
        BadgeColorSpec(
            key = "teal",
            label = "Petrol",
            lightContainer = Color(0xFFCCFBF1),
            lightContent = Color(0xFF0F766E),
            darkContainer = Color(0xFF134E4A),
            darkContent = Color(0xFF99F6E4)
        ),
        BadgeColorSpec(
            key = "coral",
            label = "Koralle",
            lightContainer = Color(0xFFFFEDD5),
            lightContent = Color(0xFFC2410C),
            darkContainer = Color(0xFF7C2D12),
            darkContent = Color(0xFFFED7AA)
        ),
        BadgeColorSpec(
            key = "slate",
            label = "Neutral",
            lightContainer = Color(0xFFE5E7EB),
            lightContent = Color(0xFF374151),
            darkContainer = Color(0xFF374151),
            darkContent = Color(0xFFE5E7EB)
        )
    )

    fun iconFor(key: String): ImageVector =
        icons.find { it.key == key }?.vector ?: Icons.Outlined.Link

    fun colorFor(key: String): BadgeColorSpec =
        badgeColors.find { it.key == key } ?: badgeColors.first()
}
