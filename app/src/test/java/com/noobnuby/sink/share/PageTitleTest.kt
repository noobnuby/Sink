package com.noobnuby.sink.share

import java.io.IOException
import java.nio.charset.Charset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class PageTitleTest {
    private val cp949 = Charset.forName("windows-949")

    @Test fun ogTitleWinsOverTitle() =
        assertEquals("OG", parseTitle("<title>T</title><meta property=\"og:title\" content=\"OG\">"))

    @Test fun ogTitleInAnyAttributeStyle() {
        assertEquals("a > b", parseTitle("<META content='a > b' data-x property='og:title' />"))
        assertEquals("It's", parseTitle("<meta name=og:title content=\"It's\">"))
    }

    @Test fun fallsBackToTitle() {
        assertEquals("T", parseTitle("<html><TITLE lang=ko>T</TITLE>"))
        assertEquals("T", parseTitle("<meta property='og:title' content=' '><title>T</title>"))
    }

    @Test fun noTitle() {
        assertNull(parseTitle(""))
        assertNull(parseTitle("<title> &nbsp;\n</title>"))
        assertNull(parseTitle("<p>본문</p>"))
        assertNull(parseTitle("<title>잘린 제목"))
        assertNull(parseTitle("<meta property=\"og:title\" content=\"잘"))
    }

    @Test fun decodesEntitiesAndWhitespace() =
        assertEquals(
            "A & B \"c\" 'd' 'e' <b> 한 😀 &lt; AT&T",
            parseTitle(
                "<title>\n A &amp; B  &quot;c&quot;&nbsp;&#39;d&#39; &apos;e&apos;\t&lt;b&gt; " +
                    "&#54620; &#x1F600; &amp;lt; AT&T </title>",
            ),
        )

    @Test fun ignoresCommentsScriptsAndSvg() =
        assertEquals(
            "진짜",
            parseTitle(
                "<!-- <title>주석</title> --><script>'<title>코드</title>'</script>" +
                    "<svg><title>아이콘</title></svg><title>진짜</title>",
            ),
        )

    @Test fun veryLongTitleIsCut() = assertEquals(500, parseTitle("<title>${"가".repeat(5000)}</title>")!!.length)

    @Test fun charsetFromHeader() =
        assertEquals("한글", decodeHtml("한글".toByteArray(cp949), "text/html; charset=\"EUC-KR\""))

    @Test fun charsetFromMeta() {
        for (meta in listOf(
            "<meta charset=euc-kr>",
            "<meta http-equiv='Content-Type' content='text/html; charset=ks_c_5601-1987'>",
        )) {
            // '똠'은 표준 euc-kr에 없고 확장 문자표에만 있다.
            val html = "$meta<title>똠방각하</title>"
            assertEquals(html, decodeHtml(html.toByteArray(cp949), "text/html"))
        }
    }

    @Test fun headerWinsOverMetaAndUnknownCharsetIsIgnored() {
        val html = "<meta charset=euc-kr>한글"
        assertEquals(html, decodeHtml(html.toByteArray(), "text/html;charset=utf-8"))
        assertEquals(html, decodeHtml(html.toByteArray(cp949), "text/html; charset=nope"))
        assertEquals("한글", decodeHtml("한글".toByteArray(), "text/html"))
    }

    @Test fun fetchesTitle() = TestServer { Reply("<title>제목</title>") }.use {
        assertEquals("제목", fetchTitle(it.url))
    }

    @Test fun fetchesEucKrPage() = TestServer {
        Reply(type = "text/html", body = "<meta charset=euc-kr><title>한글</title>".toByteArray(cp949))
    }.use { assertEquals("한글", fetchTitle(it.url)) }

    @Test fun followsRedirectsIncludingRelative() = TestServer {
        when (it) {
            "/a/1" -> Reply(status = 302, location = "../b?x=1")
            "/b?x=1" -> Reply(status = 308, location = "/c#frag")
            else -> Reply("<title>끝</title>")
        }
    }.use {
        assertEquals("끝", fetchTitle("${it.url}/a/1"))
        assertEquals(listOf("/a/1", "/b?x=1", "/c"), it.requests)
    }

    @Test fun redirectLoopEnds() = TestServer { Reply(status = 302, location = "/again") }.use {
        assertNull(fetchTitle(it.url))
        assertTrue(it.requests.size <= 11)
    }

    @Test fun redirectToOtherSchemeIsNotFollowed() =
        TestServer { Reply(status = 302, location = "intent://x") }.use { assertNull(fetchTitle(it.url)) }

    // 로컬 서버에는 TLS가 없으므로, https로 넘어가려다 연결에 실패하는 것으로 따라간다는 사실을 확인한다.
    @Test fun redirectFromHttpToHttpsIsFollowed() {
        TestServer { Reply("") }.use { target ->
            TestServer { Reply(status = 301, location = target.url.replace("http:", "https:")) }.use {
                assertThrows(IOException::class.java) { fetchTitle(it.url) }
            }
        }
    }

    @Test fun nonHtmlIsIgnored() {
        for (type in listOf("application/pdf", "text/plain", null)) {
            TestServer { Reply(type = type, body = "<title>X</title>".toByteArray()) }.use { assertNull(fetchTitle(it.url)) }
        }
    }

    @Test fun titleBeyondSizeLimitIsNotRead() = TestServer {
        Reply(" ".repeat(MAX_PAGE_BYTES) + "<title>X</title>")
    }.use { assertNull(fetchTitle(it.url)) }

    @Test fun hugePageWithTitleAtTop() = TestServer {
        Reply("<title>X</title>" + " ".repeat(MAX_PAGE_BYTES * 2))
    }.use { assertEquals("X", fetchTitle(it.url)) }

    @Test fun permanentErrorGivesNoTitle() =
        TestServer { Reply(status = 404, body = "<title>없는 페이지</title>".toByteArray()) }.use { assertNull(fetchTitle(it.url)) }

    @Test fun temporaryErrorsThrow() {
        for (status in listOf(429, 503)) {
            TestServer { Reply(status = status) }.use { assertThrows(IOException::class.java) { fetchTitle(it.url) } }
        }
        val closed = TestServer { Reply("") }.apply { close() }
        assertThrows(IOException::class.java) { fetchTitle(closed.url) }
    }

    @Test fun koreanPathIsEncodedOnceAndExistingEscapesStay() = TestServer { Reply("<title>X</title>") }.use {
        fetchTitle("${it.url}/글%20a?q=나")
        assertEquals(listOf("/%EA%B8%80%20a?q=%EB%82%98"), it.requests)
    }

    @Test fun onlyHttpAndHttps() {
        assertNull(fetchTitle("file:///etc/hosts"))
        assertNull(fetchTitle("ftp://127.0.0.1/x"))
        assertNull(fetchTitle("주소 아님"))
    }

    private fun parseTitle(html: String) = parsePage(html).title

    private fun fetchTitle(url: String) = fetchPage(url)?.title

    @Test fun imageFromOpenGraphThenTwitter() {
        val twitter = "<meta name='twitter:image' content='/t.png'>"
        assertEquals("/t.png", parsePage(twitter).imageUrl)
        assertEquals("/o.png?a=1&b=2", parsePage("$twitter<meta property='og:image' content='/o.png?a=1&amp;b=2'>").imageUrl)
        assertNull(parsePage("<meta property='og:image' content=' '><img src='/x.png'>").imageUrl)
    }

    @Test fun relativeImageUsesAddressAfterRedirect() = TestServer { path ->
        if (path == "/a") Reply(status = 302, location = "/post/1") else Reply("<meta property='og:image' content='x.png'>")
    }.use { assertEquals("${it.url}/post/x.png", fetchPage("${it.url}/a")?.imageUrl) }

    @Test fun dataImageIsIgnored() =
        TestServer { Reply("<meta property='og:image' content='data:image/png;base64,AA'>") }
            .use { assertNull(fetchPage(it.url)?.imageUrl) }

    @Test fun onlyImagesWithinSizeLimit() {
        TestServer { Reply(type = "image/png", body = ByteArray(10)) }.use { assertEquals(10, fetchImage(it.url)?.size) }
        TestServer { Reply("<p>") }.use { assertNull(fetchImage(it.url)) }
        TestServer { Reply(type = "image/png", body = ByteArray(MAX_IMAGE_BYTES + 1)) }.use { assertNull(fetchImage(it.url)) }
    }
}
