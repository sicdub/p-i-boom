package com.sicdub.piboom

import com.sicdub.piboom.data.AppRepository
import com.sicdub.piboom.data.BookmarkletParser
import com.sicdub.piboom.model.Bookmarklet
import com.sicdub.piboom.model.PersistedAppState
import com.sicdub.piboom.notifications.DmNotificationManager
import com.sicdub.piboom.web.PiAssetCache
import com.sicdub.piboom.web.PiUrlPolicy
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.nio.file.Files

class PiBoomCoreTest {

    @Test
    fun parseStripsJavascriptPrefixAndDecodesPercentEncodedSnippet() {
        val raw = "javascript:(function()%7Balert(%22hi%22)%3B%7D)()"
        val parsed = BookmarkletParser.parse(raw)
        assertTrue(parsed.wasUrlDecoded)
        assertEquals("(function(){alert(\"hi\");})()", parsed.cleanedCode)
        assertNull(parsed.warning)
    }

    @Test
    fun parseDecodesPartiallyEncodedSnippetContainingStrayPercentSign() {
        val raw = "javascript:var%20ib=x.replace(%22%%22,%22%22)%3Bresolve(ib%3C=0)"
        val parsed = BookmarkletParser.parse(raw)
        assertTrue(parsed.wasUrlDecoded)
        assertEquals("var ib=x.replace(\"%\",\"\");resolve(ib<=0)", parsed.cleanedCode)
        assertNull(parsed.warning)
    }

    @Test
    fun parseFlagsUnbalancedBraces() {
        val parsed = BookmarkletParser.parse("javascript:(function(){ console.log(1);")
        assertNotNull(parsed.warning)
    }

    @Test
    fun urlPolicyAllowsOnlyPonyIslandHosts() {
        assertTrue(PiUrlPolicy.isPonyIslandUrl("https://ponyisland.net/"))
        assertTrue(PiUrlPolicy.isPonyIslandUrl("https://ponyisland.net/#!/?src=ponies&sub=stables"))
        assertTrue(PiUrlPolicy.isPonyIslandUrl("https://img.ponyisland.net/img/pony/123"))

        assertFalse(PiUrlPolicy.isPonyIslandUrl("https://google.com"))
        assertFalse(PiUrlPolicy.isPonyIslandUrl("https://evilponyisland.net/"))
        assertFalse(PiUrlPolicy.isPonyIslandUrl("https://ponyisland.net.evil.com/"))
        assertFalse(PiUrlPolicy.isPonyIslandUrl("javascript:alert(1)"))
    }

    @Test
    fun urlPolicyNormalizesAndExtractsSpaHashes() {
        assertEquals(
            "https://ponyisland.net/#!/?src=forum",
            PiUrlPolicy.normalizePonyIslandUrl("forum")
        )
        assertEquals(
            "#!/?src=store&sub=pony_market",
            PiUrlPolicy.extractSpaHash("https://ponyisland.net/#!/?src=store&sub=pony_market")
        )
        assertNull(PiUrlPolicy.extractSpaHash("https://ponyisland.net/"))
        assertNull(PiUrlPolicy.normalizePonyIslandUrl("https://discord.gg/example"))
    }

    @Test
    fun assetCacheTargetsStaticVersionedAndColorizeAssets() {
        assertTrue(PiAssetCache.isStaticAssetUrl("https://ponyisland.net/img/pony/12345?modified=1794013260&size=400"))
        assertTrue(PiAssetCache.isImmutableVersionedAsset("https://ponyisland.net/img/pony/12345?modified=1794013260&size=400"))
        assertTrue(PiAssetCache.isStaticAssetUrl("https://ponyisland.net/static/theme/main.css?26.12.06.1"))
        assertTrue(PiAssetCache.isStaticAssetUrl("https://ponyisland.net/colorize.php?Main[]=000000"))
        assertFalse(PiAssetCache.isStaticAssetUrl("https://ponyisland.net/#!/?src=quests"))
        assertFalse(PiAssetCache.isStaticAssetUrl("https://ponyisland.net/api/quest"))
    }

    @Test
    fun dmNotificationParserDetectsVerifiedContactCounterAndFallbacks() {
        val headerCounterHtml = """<header class='logged_in'><span class='contact'><span class='counter'>2</span><a href="#!/?src=contact&amp;sub=messages">Contact</a></span></header>"""
        assertEquals(2, DmNotificationManager.parseUnreadCountFromHtml(headerCounterHtml))

        val emptyCounterHtml = """<header class='logged_in'><span class='contact'><span class='counter'></span><a href="#!/?src=contact&amp;sub=messages">Contact</a></span></header>"""
        assertEquals(0, DmNotificationManager.parseUnreadCountFromHtml(emptyCounterHtml))

        val loggedOutHtml = """<html><body><form><input type="password"></form></body></html>"""
        assertNull(DmNotificationManager.parseUnreadCountFromHtml(loggedOutHtml))
    }

    @Test
    fun defaultBookmarkletsAreValidAndCleanlyDecoded() {
        val defaults = PersistedAppState.defaultBookmarklets()
        assertTrue(defaults.isNotEmpty())
        val byName = defaults.associateBy { it.name }
        assertTrue(byName.keys.containsAll(listOf("CS", "SU", "VF", "AP", "PA", "NA", "PM")))

        defaults.forEach { bm ->
            val parsed = BookmarkletParser.parse(bm.code)
            assertNull("Bookmarklet ${bm.name} had parser warning: ${parsed.warning}", parsed.warning)
            assertFalse("Bookmarklet ${bm.name} still looks URL-encoded", parsed.wasUrlDecoded)
            assertTrue(parsed.cleanedCode.isNotBlank())
        }

        assertTrue(byName.getValue("CS").code.contains("""["Schedule"]"""))
        assertTrue(byName.getValue("VF").code.contains("""["Mass Vet","Mass Feed"]"""))
        assertTrue(byName.getValue("AP").code.contains("""$('img.pny')"""))
        assertTrue(byName.getValue("NA").code.contains("""`Account=${'$'}{accountIds[nxtIndex]}`"""))
        assertTrue(byName.getValue("PA").code.contains("""`Account=${'$'}{accountIds[prvIndex]}`"""))
        assertTrue(byName.getValue("PM").code.contains("""ui_action_cmdExec('pony_buy','PonyID='+p+'&PonyGold='+pg"""))
        assertTrue(byName.getValue("PM").code.contains("""/^\d{4}-\d{2}-\d{2}${'$'}/.test(iso)"""))
    }

    @Test
    fun appRepositorySeedsDefaultsOnFreshInstallOnlyAndNeverOverwritesExistingBookmarklets() {
        val tmpDir = Files.createTempDirectory("piboom-repo-test").toFile()
        try {
            // 1. Fresh install -> seeds shipped defaults and persists them to disk
            val freshFile = File(tmpDir, "fresh_state.json")
            val freshRepo = AppRepository(freshFile)
            assertTrue(freshFile.exists())
            assertEquals(PersistedAppState.defaultBookmarklets().size, freshRepo.state.value.bookmarklets.size)

            // 2. Existing install with custom bookmarklet -> update must NOT add or overwrite defaults
            val existingFile = File(tmpDir, "existing_state.json")
            val customOnly = PersistedAppState(
                bookmarklets = listOf(
                    Bookmarklet(id = "user-1", name = "My Custom", code = "alert(1);", order = 0)
                )
            )
            val testJson = Json { encodeDefaults = true }
            existingFile.writeText(testJson.encodeToString(customOnly))

            val upgradedRepo = AppRepository(existingFile)
            assertEquals(1, upgradedRepo.state.value.bookmarklets.size)
            assertEquals("My Custom", upgradedRepo.state.value.bookmarklets.first().name)
            assertEquals("alert(1);", upgradedRepo.state.value.bookmarklets.first().code)
        } finally {
            tmpDir.deleteRecursively()
        }
    }
}
