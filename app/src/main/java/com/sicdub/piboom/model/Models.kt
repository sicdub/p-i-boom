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
enum class BookmarkletPlacement {
    BOTTOM_BAR,
    SIDEBAR
}

@Serializable
data class Bookmarklet(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val code: String,
    val savedAtMillis: Long = System.currentTimeMillis(),
    val iconKey: String = "bolt",
    val customBadgeText: String = "",
    val colorKey: String = "rainbow_blue",
    val customColorHex: String? = null,
    val placement: BookmarkletPlacement = BookmarkletPlacement.BOTTOM_BAR,
    val order: Int = 0
)

@Serializable
data class BookmarkletBackupBundle(
    val version: Int = 1,
    val exportedAtMillis: Long = System.currentTimeMillis(),
    val bookmarklets: List<Bookmarklet> = emptyList()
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
    val activeAccountId: String? = null,
    val dmNotificationsEnabled: Boolean = false,
    val dmCheckIntervalMinutes: Int = 30,
    val lastNotifiedUnreadCount: Int = 0,
    val showBookmarkletLabels: Boolean = false
) {
    companion object {
        const val DEFAULT_PI_HOME = "https://ponyisland.net/"
        const val DEFAULT_PI_MESSAGES = "https://ponyisland.net/#!/?src=contact&sub=messages"
    }
}

@Serializable
data class PersistedAppState(
    val settings: AppSettings = AppSettings(),
    val bookmarklets: List<Bookmarklet> = defaultBookmarklets(),
    val quicklinks: List<Quicklink> = defaultQuicklinks()
) {
    val bottomBarBookmarklets: List<Bookmarklet>
        get() = bookmarklets
            .filter { it.placement == BookmarkletPlacement.BOTTOM_BAR }
            .sortedBy { it.order }

    val sidebarBookmarklets: List<Bookmarklet>
        get() = bookmarklets
            .filter { it.placement == BookmarkletPlacement.SIDEBAR }
            .sortedBy { it.order }

    companion object {
        const val MAX_BOTTOM_BAR_BOOKMARKLETS = 8

        fun defaultBookmarklets(): List<Bookmarklet> = listOf(
            Bookmarklet(
                id = "bm-starter-reload",
                name = "Reload",
                code = "location.reload();",
                iconKey = "bolt",
                colorKey = "rainbow_blue",
                customColorHex = "#2563EB",
                placement = BookmarkletPlacement.BOTTOM_BAR,
                order = 0
            )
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
                id = "ql-user",
                label = "User",
                url = "https://ponyisland.net/#!/?src=user&sub=presentation",
                iconKey = "palette",
                order = 1
            ),
            Quicklink(
                id = "ql-stable",
                label = "Stable",
                url = "https://ponyisland.net/#!/?src=ponies&sub=stables",
                iconKey = "pets",
                order = 2
            ),
            Quicklink(
                id = "ql-newborns",
                label = "Newborns",
                url = "https://ponyisland.net/#!/?src=main&sub=newborns",
                iconKey = "sparkle",
                order = 3
            ),
            Quicklink(
                id = "ql-messages",
                label = "Messages",
                url = "https://ponyisland.net/#!/?src=contact&sub=messages",
                iconKey = "mail",
                order = 4
            ),
            Quicklink(
                id = "ql-quests",
                label = "Quests",
                url = "https://ponyisland.net/#!/?src=quests",
                iconKey = "star",
                order = 5
            ),
            Quicklink(
                id = "ql-contests",
                label = "Contests",
                url = "https://ponyisland.net/#!/?src=contests&sub=contests",
                iconKey = "trophy",
                order = 6
            ),
            Quicklink(
                id = "ql-forums",
                label = "Forums",
                url = "https://ponyisland.net/#!/?src=community&sub=forums",
                iconKey = "forum",
                order = 7
            ),
            Quicklink(
                id = "ql-market",
                label = "Market",
                url = "https://ponyisland.net/#!/?src=store&sub=items",
                iconKey = "store",
                order = 8
            ),
            Quicklink(
                id = "ql-pony-market",
                label = "Pony Market",
                url = "https://ponyisland.net/#!/?src=store&sub=pony_market",
                iconKey = "pets",
                order = 9
            ),
            Quicklink(
                id = "ql-auctions",
                label = "Auctions",
                url = "https://ponyisland.net/#!/?src=auctions&sub=auctions",
                iconKey = "savings",
                order = 10
            )
        )
    }
}
