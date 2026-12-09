package com.focusharbor.service.accessibility

import com.focusharbor.data.repository.PrototypeDefaults
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebsiteBlockPolicyTest {

    private val blocked = listOf("reddit.com", "twitter.com")

    @Test
    fun matchesExactHostAndSubdomainsIncludingWww() {
        assertTrue(WebsiteBlockPolicy.isBlocked("reddit.com", blocked))
        assertTrue(WebsiteBlockPolicy.isBlocked("www.reddit.com", blocked))
        assertTrue(WebsiteBlockPolicy.isBlocked("old.reddit.com", blocked))
        assertTrue(WebsiteBlockPolicy.isBlocked("m.sub.twitter.com", blocked))
    }

    @Test
    fun matchesWithSchemePathQueryAndPortAndMixedCase() {
        assertTrue(WebsiteBlockPolicy.isBlocked("https://reddit.com/r/android?sort=top#top", blocked))
        assertTrue(WebsiteBlockPolicy.isBlocked("http://www.reddit.com:8080/login", blocked))
        assertTrue(WebsiteBlockPolicy.isBlocked("HTTPS://Old.REDDIT.Com:8443/r/All?q=test", blocked))
        assertTrue(WebsiteBlockPolicy.isBlocked("twitter.com:443/home?lang=en", blocked))
    }

    @Test
    fun rejectsSubstringFalsePositivesAndNonHostMatches() {
        assertFalse(WebsiteBlockPolicy.isBlocked("notreddit.com", blocked))
        assertFalse(WebsiteBlockPolicy.isBlocked("myreddit.com", blocked))
        assertFalse(WebsiteBlockPolicy.isBlocked("reddit.com.evil.org", blocked))
        assertFalse(WebsiteBlockPolicy.isBlocked("https://example.com/?next=reddit.com", blocked))
        assertFalse(WebsiteBlockPolicy.isBlocked("https://example.com/reddit.com", blocked))
        assertFalse(WebsiteBlockPolicy.isBlocked("chrome://reddit.com", blocked))
        assertFalse(WebsiteBlockPolicy.isBlocked("about:blank", blocked))
        assertFalse(WebsiteBlockPolicy.isBlocked("search reddit.com", blocked))
    }

    @Test
    fun emptyListNeverBlocks() {
        assertFalse(WebsiteBlockPolicy.isBlocked("https://reddit.com", emptyList()))
        assertFalse(WebsiteBlockPolicy.isBlocked("twitter.com", emptyList()))
    }

    @Test
    fun redirectUrlDefaultsWhenEmptyOrInvalid() {
        assertEquals(
            PrototypeDefaults.WEBSITE_BLOCKER_REDIRECT_URL,
            WebsiteBlockPolicy.resolveRedirectUrl(null),
        )
        assertEquals(
            PrototypeDefaults.WEBSITE_BLOCKER_REDIRECT_URL,
            WebsiteBlockPolicy.resolveRedirectUrl("   "),
        )
        assertEquals(
            PrototypeDefaults.WEBSITE_BLOCKER_REDIRECT_URL,
            WebsiteBlockPolicy.resolveRedirectUrl("hadithbd.com"),
        )
        assertEquals(
            "https://quran.com/1",
            WebsiteBlockPolicy.resolveRedirectUrl("  HTTPS://quran.com/1 "),
        )
    }

    @Test
    fun findsUrlBarFromTopEditTextOrHttpWwwFallback() {
        val editTextWin = listOf(
            BrowserUrlNodeCandidate(
                index = 0,
                className = "android.widget.EditText",
                text = "search reddit.com",
                boundsTop = 80,
            ),
            BrowserUrlNodeCandidate(
                index = 1,
                className = "android.widget.EditText",
                text = "https://old.reddit.com/r/focus",
                boundsTop = 100,
            ),
            BrowserUrlNodeCandidate(
                index = 2,
                className = "android.widget.EditText",
                text = "footer.example.com",
                boundsTop = 1800,
            ),
        )
        assertEquals(
            1,
            WebsiteBlockPolicy.findUrlBarCandidateIndex(
                candidates = editTextWin,
                windowTop = 0,
                windowHeight = 2400,
            ),
        )

        val fallbackWin = listOf(
            BrowserUrlNodeCandidate(
                index = 0,
                className = "android.widget.TextView",
                text = "Home",
                boundsTop = 90,
            ),
            BrowserUrlNodeCandidate(
                index = 1,
                className = "android.widget.TextView",
                text = "www.reddit.com/r/news",
                boundsTop = 110,
            ),
        )
        assertEquals(
            1,
            WebsiteBlockPolicy.findUrlBarCandidateIndex(
                candidates = fallbackWin,
                windowTop = 0,
                windowHeight = 2400,
            ),
        )

        assertNull(
            WebsiteBlockPolicy.findUrlBarCandidateIndex(
                candidates = listOf(
                    BrowserUrlNodeCandidate(
                        index = 0,
                        className = "android.widget.TextView",
                        text = "reddit.com",
                        boundsTop = 100,
                    ),
                ),
                windowTop = 0,
                windowHeight = 2400,
            ),
        )
    }
}
