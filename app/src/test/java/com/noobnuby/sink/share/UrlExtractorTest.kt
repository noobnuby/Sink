package com.noobnuby.sink.share

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class UrlExtractorTest {
    private fun check(expected: String, text: String) = assertEquals(text, expected, extractUrl(text))

    @Test fun plainUrl() = check("https://a.com/x?y=1&z=2#top", "https://a.com/x?y=1&z=2#top")

    @Test fun firstOfSeveral() = check("http://a.com", "보기 http://a.com 그리고 https://b.com")

    @Test fun titleAndUrlTogether() {
        check("https://a.com/1", "좋은 글\nhttps://a.com/1")
        check("https://a.com/1", "좋은 글https://a.com/1\n공유함")
    }

    @Test fun noUrl() {
        assertNull(extractUrl(""))
        assertNull(extractUrl("그냥 글 www.a.com ftp://a.com"))
        assertNull(extractUrl("https:// 와 http://..."))
    }

    @Test fun skipsBrokenUrlBeforeRealOne() = check("https://a.com", "https://... https://a.com")

    @Test fun schemeIsLowercased() = check("https://A.com/Path", "HTTPS://A.com/Path")

    @Test fun trailingPunctuation() {
        for (tail in listOf(".", ",", "!", "?", "…", "。", ")", ").", "]", "'", "\"", "”", "」", ">", "~", "ㅋㅋㅋ")) {
            check("https://a.com/x", "https://a.com/x$tail")
        }
        check("https://a.com/x/", "https://a.com/x/.")
    }

    @Test fun balancedParenthesesStay() {
        check("https://a.com/wiki/B_(c)", "https://a.com/wiki/B_(c)")
        check("https://a.com/wiki/B_(c)", "(https://a.com/wiki/B_(c)).")
        check("https://a.com/wiki/B_(c)", "https://a.com/wiki/B_(c)를 봐")
    }

    @Test fun textAfterClosingParenthesis() = check("https://a.com/x", "[글](https://a.com/x)인데요 좋아요")

    @Test fun koreanParticles() {
        for (p in listOf("를", "은", "에서", "으로", "이랑", "입니다", "까지")) {
            check("https://a.com/x", "https://a.com/x$p 봐")
            check("https://a.com/", "https://a.com/$p 봐")
            check("https://a.com", "https://a.com$p 봐")
        }
        check("https://a.com/x", "(https://a.com/x)를.")
    }

    @Test fun anyKoreanGluedToDomain() = check("https://a.com", "https://a.com보세요")

    @Test fun koreanInsideUrlStays() {
        check("https://ko.wikipedia.org/wiki/서울", "https://ko.wikipedia.org/wiki/서울")
        check("https://a.com/글-제목은", "https://a.com/글-제목은")
        check("https://a.com/?q=이", "https://a.com/?q=이")
        check("https://한글.한국/길", "https://한글.한국/길")
    }

    @Test fun invisibleSpacesEndTheUrl() {
        check("https://a.com/x", "https://a.com/x\u00a0끝")
        check("https://a.com/x", "https://a.com/x\u200b끝")
    }

    @Test fun keepsOneLetterKoreanPath() {
        check("https://ko.wikipedia.org/wiki/이", "https://ko.wikipedia.org/wiki/이")
        check("https://ko.wikipedia.org/wiki/이", "이 - 위키백과\nhttps://ko.wikipedia.org/wiki/이\n")
    }
}
