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
    fun urlPolicyNormalizesShortcutsToPonyIsland() {
        assertEquals(
            "https://ponyisland.net/#!/?src=forum",
            PiUrlPolicy.normalizePonyIslandUrl("forum")
        )
        assertEquals(
            "https://ponyisland.net/#!/?src=ponies&sub=stables",
            PiUrlPolicy.normalizePonyIslandUrl("#!/?src=ponies&sub=stables")
        )
        assertNull(PiUrlPolicy.normalizePonyIslandUrl("https://discord.gg/example"))
    }

    @Test
    fun assetCacheTargetsOnlyStaticAssetsAndPonyImages() {
        assertTrue(PiAssetCache.isStaticAssetUrl("https://ponyisland.net/img/pony/12345?size=400&state=a"))
        assertTrue(PiAssetCache.isLongLivedImageAsset("https://ponyisland.net/img/pony/12345?size=400"))
        assertTrue(PiAssetCache.isStaticAssetUrl("https://ponyisland.net/assets/app.css"))
        assertFalse(PiAssetCache.isStaticAssetUrl("https://ponyisland.net/#!/?src=quests"))
        assertFalse(PiAssetCache.isStaticAssetUrl("https://ponyisland.net/api/quest"))
    }

    @Test
    fun dmNotificationParserDetectsUnreadCounts() {
        val htmlWithUnread = """<a href="#!/?src=contact&sub=messages">Messages (3)</a>"""
        assertEquals(3, DmNotificationManager.parseUnreadCountFromHtml(htmlWithUnread))

        val htmlZero = """<a href="#!/?src=contact&sub=messages">Messages</a><a href="?logout">Logout</a>"""
        assertEquals(0, DmNotificationManager.parseUnreadCountFromHtml(htmlZero))

        val loggedOutHtml = """<html><body><form><input type="password"></form></body></html>"""
        assertNull(DmNotificationManager.parseUnreadCountFromHtml(loggedOutHtml))
    }
}
