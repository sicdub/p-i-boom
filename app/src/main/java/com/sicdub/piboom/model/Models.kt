package com.sicdub.piboom.model

import kotlinx.serialization.Serializable
import java.util.UUID

@Serializable
enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK
}

@Serializable
enum class ThemeColorPreset {
    DYNAMIC,
    OCEAN_BLUE,
    FOREST_GREEN,
    WARM_AMBER,
    BERRY_PLUM,
    TEAL_SLATE
}

@Serializable
data class BookmarkletRow(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val order: Int = 0
)

@Serializable
data class Bookmarklet(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val code: String,
    val savedAtMillis: Long = System.currentTimeMillis(),
    val iconKey: String = "bolt",
    val customBadgeText: String = "",
    val colorKey: String = "blue",
    val rowId: String,
    val orderInRow: Int = 0
)

@Serializable
data class Quicklink(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val url: String,
    val iconKey: String = "link",
    val order: Int = 0
)

@Serializable
data class SavedAccount(
    val id: String = UUID.randomUUID().toString(),
    val label: String,
    val username: String,
    val password: String,
    val lastUsedMillis: Long = System.currentTimeMillis()
)

@Serializable
data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val themeColorPreset: ThemeColorPreset = ThemeColorPreset.DYNAMIC,
    val adaptPiDarkBackground: Boolean = false,
    val homeUrl: String = DEFAULT_PI_HOME,
    val prefetchEnabled: Boolean = true,
    val activeRowId: String = DEFAULT_ROW_ID,
    val activeAccountId: String? = null
) {
    companion object {
        const val DEFAULT_PI_HOME = "https://ponyisland.net/"
        const val DEFAULT_ROW_ID = "row-default-1"
    }
}

@Serializable
data class PersistedAppState(
    val settings: AppSettings = AppSettings(),
    val rows: List<BookmarkletRow> = defaultRows(),
    val bookmarklets: List<Bookmarklet> = emptyList(),
    val quicklinks: List<Quicklink> = defaultQuicklinks()
) {
    companion object {
        const val MAX_SLOTS_PER_ROW = 5

        fun defaultRows(): List<BookmarkletRow> = listOf(
            BookmarkletRow(id = AppSettings.DEFAULT_ROW_ID, name = "Quests", order = 0),
            BookmarkletRow(id = "row-default-2", name = "Stable", order = 1),
            BookmarkletRow(id = "row-default-3", name = "Games", order = 2)
        )

        fun defaultQuicklinks(): List<Quicklink> = listOf(
            Quicklink(
                id = "ql-home",
                label = "Home",
                url = "https://ponyisland.net/",
                iconKey = "home",
                order = 0
            ),
            Quicklink(
                id = "ql-stable",
                label = "Stable",
                url = "https://ponyisland.net/#!/?src=stables",
                iconKey = "pets",
                order = 1
            ),
            Quicklink(
                id = "ql-quests",
                label = "Quests",
                url = "https://ponyisland.net/#!/?src=quests",
                iconKey = "star",
                order = 2
            ),
            Quicklink(
                id = "ql-forum",
                label = "Forum",
                url = "https://ponyisland.net/#!/?src=forum",
                iconKey = "forum",
                order = 3
            ),
            Quicklink(
                id = "ql-mail",
                label = "Mail",
                url = "https://ponyisland.net/#!/?src=messages",
                iconKey = "mail",
                order = 4
            ),
            Quicklink(
                id = "ql-market",
                label = "Market",
                url = "https://ponyisland.net/#!/?src=market",
                iconKey = "store",
                order = 5
            )
        )
    }
}
