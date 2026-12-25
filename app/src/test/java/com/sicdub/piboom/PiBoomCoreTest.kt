package com.sicdub.piboom

import com.sicdub.piboom.data.BookmarkletParser
import com.sicdub.piboom.notifications.DmNotificationManager
import com.sicdub.piboom.web.PiAssetCache
import com.sicdub.piboom.web.PiUrlPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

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
}
