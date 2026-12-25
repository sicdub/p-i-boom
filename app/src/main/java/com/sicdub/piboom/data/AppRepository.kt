package com.sicdub.piboom.data

import android.content.Context
import com.sicdub.piboom.model.AppSettings
import com.sicdub.piboom.model.Bookmarklet
import com.sicdub.piboom.model.BookmarkletBackupBundle
import com.sicdub.piboom.model.BookmarkletPlacement
import com.sicdub.piboom.model.PersistedAppState
import com.sicdub.piboom.model.Quicklink
import com.sicdub.piboom.model.ThemeColorPreset
import com.sicdub.piboom.model.ThemeMode
import com.sicdub.piboom.web.PiUrlPolicy
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

class AppRepository internal constructor(
    private val stateFile: File
) {
    constructor(context: Context) : this(File(context.applicationContext.filesDir, "piboom_state_v1.json"))

    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val _state = MutableStateFlow(loadOrInitializeState())
    val state: StateFlow<PersistedAppState> = _state.asStateFlow()

    /**
     * Loads persisted state on startup.
     * - Fresh install (no state file yet): seeds the shipped default bookmarklets and persists them immediately
     *   so future updates recognize existing bookmarklets and never overwrite or re-inject defaults.
     * - Existing install (state file present): keeps the user's bookmarklets completely untouched (never overwrites
     *   or merges new defaults when bookmarklets already exist).
     */
    private fun loadOrInitializeState(): PersistedAppState {
        if (!stateFile.exists()) {
            val fresh = normalizeState(PersistedAppState())
            persistState(fresh)
            return fresh
        }
        return runCatching {
            val loaded = json.decodeFromString<PersistedAppState>(stateFile.readText())
            normalizeState(migrateLegacyQuicklinks(loaded))
        }.getOrElse { PersistedAppState() }
    }

    private fun persistState(state: PersistedAppState) {
        val encoded = json.encodeToString(state)
        stateFile.parentFile?.mkdirs()
        val tmp = File(stateFile.parentFile, "${stateFile.name}.tmp")
        tmp.writeText(encoded)
        if (!tmp.renameTo(stateFile)) {
            stateFile.writeText(encoded)
            tmp.delete()
        }
    }

    private fun migrateLegacyQuicklinks(state: PersistedAppState): PersistedAppState {
        val legacyDefaultIds = setOf("ql-home", "ql-stable", "ql-quests", "ql-forum", "ql-mail", "ql-market")
        val currentIds = state.quicklinks.map { it.id }.toSet()
        if (currentIds == legacyDefaultIds) {
            return state.copy(quicklinks = PersistedAppState.defaultQuicklinks())
        }
        return state
    }

    private fun normalizeState(state: PersistedAppState): PersistedAppState {
        val homeUrl = if (PiUrlPolicy.isPonyIslandUrl(state.settings.homeUrl)) {
            state.settings.homeUrl
        } else {
            AppSettings.DEFAULT_PI_HOME
        }
        val safeInterval = state.settings.dmCheckIntervalMinutes.coerceIn(15, 120)

        val rawBottom = state.bookmarklets
            .filter { it.placement == BookmarkletPlacement.BOTTOM_BAR }
            .sortedBy { it.order }
        val keptBottom = rawBottom.take(PersistedAppState.MAX_BOTTOM_BAR_BOOKMARKLETS)
            .mapIndexed { idx, bm -> bm.copy(placement = BookmarkletPlacement.BOTTOM_BAR, order = idx) }
        val overflowBottom = rawBottom.drop(PersistedAppState.MAX_BOTTOM_BAR_BOOKMARKLETS)
            .map { it.copy(placement = BookmarkletPlacement.SIDEBAR) }

        val rawSidebar = state.bookmarklets
            .filter { it.placement == BookmarkletPlacement.SIDEBAR }
            .sortedBy { it.order }
        val normalizedSidebar = (overflowBottom + rawSidebar)
            .mapIndexed { idx, bm -> bm.copy(placement = BookmarkletPlacement.SIDEBAR, order = idx) }

        return state.copy(
            settings = state.settings.copy(
                homeUrl = homeUrl,
                dmCheckIntervalMinutes = safeInterval
            ),
            bookmarklets = keptBottom + normalizedSidebar,
            quicklinks = state.quicklinks.sortedBy { it.order }.mapIndexed { i, q -> q.copy(order = i) }
        )
    }

    private fun update(transform: (PersistedAppState) -> PersistedAppState) {
        val next = normalizeState(transform(_state.value))
        persistState(next)
        _state.value = next
    }

    // --- Settings ---

    fun setThemeMode(mode: ThemeMode) = update {
        it.copy(settings = it.settings.copy(themeMode = mode))
    }

    fun setThemeColorPreset(preset: ThemeColorPreset) = update {
        it.copy(settings = it.settings.copy(themeColorPreset = preset))
    }

    fun setAdaptPiDarkBackground(enabled: Boolean) = update {
        it.copy(settings = it.settings.copy(adaptPiDarkBackground = enabled))
    }

    fun setPrefetchEnabled(enabled: Boolean) = update {
        it.copy(settings = it.settings.copy(prefetchEnabled = enabled))
    }

    fun setShowBookmarkletLabels(show: Boolean) = update {
        it.copy(settings = it.settings.copy(showBookmarkletLabels = show))
    }

    fun setDmNotificationsEnabled(enabled: Boolean) = update {
        it.copy(settings = it.settings.copy(dmNotificationsEnabled = enabled))
    }

    fun setDmCheckIntervalMinutes(minutes: Int) = update {
        it.copy(settings = it.settings.copy(dmCheckIntervalMinutes = minutes))
    }

    fun setLastNotifiedUnreadCount(count: Int) = update {
        it.copy(settings = it.settings.copy(lastNotifiedUnreadCount = count.coerceAtLeast(0)))
    }

    fun setHomeUrl(url: String): Boolean {
        if (!PiUrlPolicy.isPonyIslandUrl(url)) return false
        update { it.copy(settings = it.settings.copy(homeUrl = url)) }
        return true
    }

    fun resetHomeUrl() = update {
        it.copy(settings = it.settings.copy(homeUrl = AppSettings.DEFAULT_PI_HOME))
    }

    fun setActiveAccountId(accountId: String?) = update {
        it.copy(settings = it.settings.copy(activeAccountId = accountId))
    }

    // --- Bookmarklets ---

    fun addOrUpdateBookmarklet(
        existingId: String? = null,
        name: String,
        rawCode: String,
        iconKey: String,
        customBadgeText: String,
        colorKey: String,
        customColorHex: String?,
        placement: BookmarkletPlacement
    ): Bookmarklet {
        val cleanedCode = BookmarkletParser.parse(rawCode).cleanedCode
        val trimmedName = name.trim().ifBlank { "Bookmarklet" }
        val existing = existingId?.let { id -> _state.value.bookmarklets.find { it.id == id } }

        val effectivePlacement = if (
            placement == BookmarkletPlacement.BOTTOM_BAR &&
            existing?.placement != BookmarkletPlacement.BOTTOM_BAR &&
            _state.value.bottomBarBookmarklets.size >= PersistedAppState.MAX_BOTTOM_BAR_BOOKMARKLETS
        ) {
            BookmarkletPlacement.SIDEBAR
        } else {
            placement
        }

        val targetOrder = if (existing != null && existing.placement == effectivePlacement) {
            existing.order
        } else {
            _state.value.bookmarklets.count { it.placement == effectivePlacement && it.id != existingId }
        }

        val item = Bookmarklet(
            id = existing?.id ?: UUID.randomUUID().toString(),
            name = trimmedName,
            code = cleanedCode,
            savedAtMillis = existing?.savedAtMillis ?: System.currentTimeMillis(),
            iconKey = iconKey,
            customBadgeText = customBadgeText.trim().take(2),
            colorKey = colorKey,
            customColorHex = customColorHex,
            placement = effectivePlacement,
            order = targetOrder
        )

        update { s ->
            val without = s.bookmarklets.filterNot { it.id == item.id }
            s.copy(bookmarklets = without + item)
        }
        return item
    }

    fun deleteBookmarklet(bookmarkletId: String) = update { s ->
        s.copy(bookmarklets = s.bookmarklets.filterNot { it.id == bookmarkletId })
    }

    fun moveBookmarklet(
        bookmarkletId: String,
        targetPlacement: BookmarkletPlacement,
        targetIndex: Int
    ) = update { s ->
        val item = s.bookmarklets.find { it.id == bookmarkletId } ?: return@update s
        val bottom = s.bottomBarBookmarklets.filterNot { it.id == bookmarkletId }.toMutableList()
        val sidebar = s.sidebarBookmarklets.filterNot { it.id == bookmarkletId }.toMutableList()

        val moved = item.copy(placement = targetPlacement)
        when (targetPlacement) {
            BookmarkletPlacement.BOTTOM_BAR -> {
                val safeIdx = targetIndex.coerceIn(0, bottom.size)
                bottom.add(safeIdx, moved)
                while (bottom.size > PersistedAppState.MAX_BOTTOM_BAR_BOOKMARKLETS) {
                    val overflow = bottom.removeAt(bottom.lastIndex)
                    sidebar.add(0, overflow.copy(placement = BookmarkletPlacement.SIDEBAR))
                }
            }
            BookmarkletPlacement.SIDEBAR -> {
                val safeIdx = targetIndex.coerceIn(0, sidebar.size)
                sidebar.add(safeIdx, moved)
            }
        }

        val reindexedBottom = bottom.mapIndexed { idx, bm -> bm.copy(placement = BookmarkletPlacement.BOTTOM_BAR, order = idx) }
        val reindexedSidebar = sidebar.mapIndexed { idx, bm -> bm.copy(placement = BookmarkletPlacement.SIDEBAR, order = idx) }
        s.copy(bookmarklets = reindexedBottom + reindexedSidebar)
    }

    fun moveBookmarkletWithinPlacement(bookmarkletId: String, delta: Int) {
        val current = _state.value.bookmarklets.find { it.id == bookmarkletId } ?: return
        val list = if (current.placement == BookmarkletPlacement.BOTTOM_BAR) {
            _state.value.bottomBarBookmarklets
        } else {
            _state.value.sidebarBookmarklets
        }
        val idx = list.indexOfFirst { it.id == bookmarkletId }
        val target = idx + delta
        if (idx < 0 || target !in list.indices) return
        moveBookmarklet(bookmarkletId, current.placement, target)
    }

    // --- Bookmarklet Backup Export / Import ---

    fun exportBookmarkletsJson(): String {
        val bundle = BookmarkletBackupBundle(
            version = 1,
            exportedAtMillis = System.currentTimeMillis(),
            bookmarklets = _state.value.bookmarklets
        )
        return json.encodeToString(bundle)
    }

    /**
     * Imports a JSON backup bundle (or raw list of Bookmarklets), merging cleanly without duplicating
     * entries that already have the same name + code. Returns count of newly imported bookmarklets.
     */
    fun importBookmarkletsJson(rawJson: String): Result<Int> = runCatching {
        val trimmed = rawJson.trim()
        val incoming: List<Bookmarklet> = runCatching {
            json.decodeFromString<BookmarkletBackupBundle>(trimmed).bookmarklets
        }.getOrElse {
            json.decodeFromString<List<Bookmarklet>>(trimmed)
        }
        require(incoming.isNotEmpty()) { "Backup enthält keine Bookmarklets." }

        var addedCount = 0
        update { s ->
            val existingKeys = s.bookmarklets.map { "${it.name.lowercase()}::${it.code}" }.toMutableSet()
            val merged = s.bookmarklets.toMutableList()
            for (bm in incoming) {
                val key = "${bm.name.lowercase()}::${bm.code}"
                if (existingKeys.add(key)) {
                    merged.add(bm.copy(id = UUID.randomUUID().toString()))
                    addedCount++
                }
            }
            s.copy(bookmarklets = merged)
        }
        addedCount
    }

    // --- Quicklinks ---

    fun addOrUpdateQuicklink(
        existingId: String? = null,
        label: String,
        url: String,
        iconKey: String
    ): Boolean {
        val normalizedUrl = PiUrlPolicy.normalizePonyIslandUrl(url) ?: return false
        update { s ->
            val existing = existingId?.let { id -> s.quicklinks.find { it.id == id } }
            val item = Quicklink(
                id = existing?.id ?: UUID.randomUUID().toString(),
                label = label.trim().ifBlank { "PI Link" },
                url = normalizedUrl,
                iconKey = iconKey,
                order = existing?.order ?: s.quicklinks.size
            )
            val others = s.quicklinks.filterNot { it.id == item.id }
            s.copy(quicklinks = (others + item).sortedBy { it.order })
        }
        return true
    }

    fun deleteQuicklink(quicklinkId: String) = update { s ->
        s.copy(quicklinks = s.quicklinks.filterNot { it.id == quicklinkId })
    }

    fun moveQuicklink(quicklinkId: String, delta: Int) = update { s ->
        val list = s.quicklinks.sortedBy { it.order }.toMutableList()
        val idx = list.indexOfFirst { it.id == quicklinkId }
        val target = idx + delta
        if (idx < 0 || target !in list.indices) return@update s
        val removed = list.removeAt(idx)
        list.add(target, removed)
        s.copy(quicklinks = list.mapIndexed { i, q -> q.copy(order = i) })
    }
}
