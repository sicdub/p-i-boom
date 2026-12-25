package com.sicdub.piboom.data

import android.content.Context
import com.sicdub.piboom.model.AppSettings
import com.sicdub.piboom.model.Bookmarklet
import com.sicdub.piboom.model.BookmarkletRow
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

class AppRepository(context: Context) {
    private val appContext = context.applicationContext
    private val stateFile = File(appContext.filesDir, "piboom_state_v1.json")
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    private val _state = MutableStateFlow(loadState())
    val state: StateFlow<PersistedAppState> = _state.asStateFlow()

    private fun loadState(): PersistedAppState {
        if (!stateFile.exists()) return PersistedAppState()
        return runCatching {
            val loaded = json.decodeFromString<PersistedAppState>(stateFile.readText())
            normalizeState(loaded)
        }.getOrElse { PersistedAppState() }
    }

    private fun normalizeState(state: PersistedAppState): PersistedAppState {
        val rows = state.rows.ifEmpty { PersistedAppState.defaultRows() }
            .sortedBy { it.order }
            .mapIndexed { idx, r -> r.copy(order = idx) }
        val activeRowId = if (rows.any { it.id == state.settings.activeRowId }) {
            state.settings.activeRowId
        } else {
            rows.first().id
        }
        val homeUrl = if (PiUrlPolicy.isPonyIslandUrl(state.settings.homeUrl)) {
            state.settings.homeUrl
        } else {
            AppSettings.DEFAULT_PI_HOME
        }
        return state.copy(
            settings = state.settings.copy(activeRowId = activeRowId, homeUrl = homeUrl),
            rows = rows,
            quicklinks = state.quicklinks.sortedBy { it.order }.mapIndexed { i, q -> q.copy(order = i) }
        )
    }

    private fun update(transform: (PersistedAppState) -> PersistedAppState) {
        val next = normalizeState(transform(_state.value))
        val encoded = json.encodeToString(next)
        val tmp = File(appContext.filesDir, "piboom_state_v1.json.tmp")
        tmp.writeText(encoded)
        if (!tmp.renameTo(stateFile)) {
            stateFile.writeText(encoded)
            tmp.delete()
        }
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

    fun setHomeUrl(url: String): Boolean {
        if (!PiUrlPolicy.isPonyIslandUrl(url)) return false
        update { it.copy(settings = it.settings.copy(homeUrl = url)) }
        return true
    }

    fun resetHomeUrl() = update {
        it.copy(settings = it.settings.copy(homeUrl = AppSettings.DEFAULT_PI_HOME))
    }

    fun setActiveRow(rowId: String) = update {
        it.copy(settings = it.settings.copy(activeRowId = rowId))
    }

    fun setActiveAccountId(accountId: String?) = update {
        it.copy(settings = it.settings.copy(activeAccountId = accountId))
    }

    // --- Bookmarklet Rows ---

    fun addRow(name: String): BookmarkletRow {
        val trimmed = name.trim().ifBlank { "Reihe ${_state.value.rows.size + 1}" }
        val newRow = BookmarkletRow(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            order = _state.value.rows.size
        )
        update { it.copy(rows = it.rows + newRow) }
        return newRow
    }

    fun renameRow(rowId: String, newName: String) {
        val trimmed = newName.trim()
        if (trimmed.isBlank()) return
        update { s ->
            s.copy(rows = s.rows.map { if (it.id == rowId) it.copy(name = trimmed) else it })
        }
    }

    fun moveRow(rowId: String, delta: Int) {
        update { s ->
            val list = s.rows.sortedBy { it.order }.toMutableList()
            val index = list.indexOfFirst { it.id == rowId }
            val target = index + delta
            if (index < 0 || target !in list.indices) return@update s
            val item = list.removeAt(index)
            list.add(target, item)
            s.copy(rows = list.mapIndexed { idx, row -> row.copy(order = idx) })
        }
    }

    fun deleteRow(rowId: String) {
        update { s ->
            if (s.rows.size <= 1) return@update s
            val remaining = s.rows.filterNot { it.id == rowId }
            val fallbackRowId = remaining.first().id
            val reassigned = s.bookmarklets.map { bm ->
                if (bm.rowId == rowId) bm.copy(rowId = fallbackRowId) else bm
            }
            s.copy(
                rows = remaining,
                bookmarklets = reindexAllRows(reassigned)
            )
        }
    }

    // --- Bookmarklets ---

    fun countInRow(rowId: String): Int = _state.value.bookmarklets.count { it.rowId == rowId }

    fun addOrUpdateBookmarklet(
        existingId: String? = null,
        name: String,
        rawCode: String,
        iconKey: String,
        customBadgeText: String,
        colorKey: String,
        rowId: String
    ): Bookmarklet {
        val cleanedCode = BookmarkletParser.parse(rawCode).cleanedCode
        val trimmedName = name.trim().ifBlank { "Bookmarklet" }
        val existing = existingId?.let { id -> _state.value.bookmarklets.find { it.id == id } }

        val targetRowCount = _state.value.bookmarklets.count { it.rowId == rowId && it.id != existingId }
        val targetOrder = if (existing != null && existing.rowId == rowId) {
            existing.orderInRow
        } else {
            targetRowCount
        }

        val item = Bookmarklet(
            id = existing?.id ?: UUID.randomUUID().toString(),
            name = trimmedName,
            code = cleanedCode,
            savedAtMillis = existing?.savedAtMillis ?: System.currentTimeMillis(),
            iconKey = iconKey,
            customBadgeText = customBadgeText.trim().take(2),
            colorKey = colorKey,
            rowId = rowId,
            orderInRow = targetOrder
        )

        update { s ->
            val without = s.bookmarklets.filterNot { it.id == item.id }
            s.copy(bookmarklets = reindexAllRows(without + item))
        }
        return item
    }

    fun deleteBookmarklet(bookmarkletId: String) = update { s ->
        s.copy(bookmarklets = reindexAllRows(s.bookmarklets.filterNot { it.id == bookmarkletId }))
    }

    fun moveBookmarkletWithinRow(bookmarkletId: String, delta: Int) = update { s ->
        val item = s.bookmarklets.find { it.id == bookmarkletId } ?: return@update s
        val rowItems = s.bookmarklets
            .filter { it.rowId == item.rowId }
            .sortedBy { it.orderInRow }
            .toMutableList()
        val index = rowItems.indexOfFirst { it.id == bookmarkletId }
        val target = index + delta
        if (index < 0 || target !in rowItems.indices) return@update s
        val removed = rowItems.removeAt(index)
        rowItems.add(target, removed)
        val updatedRowItems = rowItems.mapIndexed { idx, bm -> bm.copy(orderInRow = idx) }
        val others = s.bookmarklets.filterNot { it.rowId == item.rowId }
        s.copy(bookmarklets = others + updatedRowItems)
    }

    fun moveBookmarkletToRow(bookmarkletId: String, targetRowId: String) = update { s ->
        val item = s.bookmarklets.find { it.id == bookmarkletId } ?: return@update s
        if (item.rowId == targetRowId) return@update s
        val targetCount = s.bookmarklets.count { it.rowId == targetRowId }
        val updated = s.bookmarklets.map { bm ->
            if (bm.id == bookmarkletId) bm.copy(rowId = targetRowId, orderInRow = targetCount) else bm
        }
        s.copy(bookmarklets = reindexAllRows(updated))
    }

    private fun reindexAllRows(list: List<Bookmarklet>): List<Bookmarklet> {
        return list.groupBy { it.rowId }.flatMap { (_, items) ->
            items.sortedBy { it.orderInRow }.mapIndexed { idx, bm -> bm.copy(orderInRow = idx) }
        }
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
