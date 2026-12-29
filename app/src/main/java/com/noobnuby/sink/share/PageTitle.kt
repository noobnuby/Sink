package com.noobnuby.sink.share

import android.net.Uri
import android.text.Html
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.IDN
import java.net.MalformedURLException
import java.net.URL
import java.nio.charset.Charset

internal const val MAX_PAGE_BYTES = 2 * 1024 * 1024
private const val MAX_TITLE_LENGTH = 500
private const val MAX_REDIRECTS = 10
private const val TIMEOUT_MS = 10_000
private const val MAX_READ_NANOS = 30_000_000_000L

// ---- HTML 해석 ----

private val ATTRIBUTE = Regex("([^\\s=/\"'>]+)\\s*=\\s*(\"[^\"]*\"|'[^']*'|[^\\s>]+)")
private val SPACES = Regex("[\\s\\p{Cntrl}\\u00a0\\u200b\\u2028\\u2029\\u3000\\ufeff]+")

/** [imageUrl]은 문서에 적힌 그대로라 상대 주소일 수 있다. */
data class PageInfo(val title: String?, val imageUrl: String?)

/** 제목은 `og:title`, 없으면 `<title>`. 이미지는 `og:image`, 없으면 `twitter:image`. */
fun parsePage(html: String): PageInfo {
    var title: String? = null
    val meta = mutableMapOf<String, String>()
    var i = html.indexOf('<')
    while (i >= 0) {
        var next = i + 1
        if (html.startsWith("<!--", i)) {
            next = html.indexOf("-->", i + 4)
        } else {
            while (next < html.length && html[next].isLetterOrDigit()) next++
            val name = html.substring(i + 1, next).lowercase()
            if (name.isNotEmpty()) {
                val end = tagEnd(html, next)
                if (end < 0) break
                when (name) {
                    "meta" -> metaProperty(html.substring(next, end))?.let { (key, value) -> meta.putIfAbsent(key, value) }
                    "title", "script", "style", "svg" -> {
                        next = html.indexOf("</$name", end, ignoreCase = true)
                        if (name == "title" && title == null && next >= 0) {
                            title = cleanTitle(decodeEntities(html.substring(end + 1, next)))
                        }
                    }
                }
                if (next >= 0) next = maxOf(next, end)
            }
        }
        // 닫히지 않은 채 끝난(잘린) 문서
        if (next < 0) break
        i = html.indexOf('<', next)
    }
    return PageInfo(meta["og:title"] ?: title, IMAGE_KEYS.firstNotNullOfOrNull(meta::get))
}

/** 태그를 닫는 `>`의 위치. 따옴표로 감싼 속성값 안의 `>`는 건너뛴다. */
private fun tagEnd(html: String, from: Int): Int {
    var i = from
    var previous = ' '
    while (i < html.length) {
        val c = html[i]
        if (c == '>') return i
        if ((c == '"' || c == '\'') && previous == '=') {
            i = html.indexOf(c, i + 1)
            if (i < 0) return -1
        }
        if (!c.isWhitespace()) previous = c
        i++
    }
    return -1
}

private val IMAGE_KEYS = listOf("og:image", "og:image:url", "og:image:secure_url", "twitter:image", "twitter:image:src")

/** 제목과 이미지에 쓰는 meta면 이름과 비어 있지 않은 값. */
private fun metaProperty(attributes: String): Pair<String, String>? {
    val values = ATTRIBUTE.findAll(attributes).associate { match ->
        val value = match.groupValues[2]
        match.groupValues[1].lowercase() to
            if (value[0] == '"' || value[0] == '\'') value.substring(1, value.length - 1) else value
    }
    val key = listOfNotNull(values["property"], values["name"]).map { it.trim().lowercase() }
        .firstOrNull { it == "og:title" || it in IMAGE_KEYS } ?: return null
    val content = decodeEntities(values["content"] ?: return null)
    // 이미지 주소는 길어도 자르면 안 된다.
    val value = if (key == "og:title") cleanTitle(content) else content.trim().ifEmpty { null }
    return value?.let { key to it }
}

// 태그로 해석되어 사라지지 않도록 '<'는 미리 바꿔 둔다.
private fun decodeEntities(s: String): String =
    Html.fromHtml(s.replace("<", "&lt;"), Html.FROM_HTML_MODE_LEGACY).toString()

/** 공백을 정리하고 지나치게 긴 제목을 자른다. 비면 null. */
internal fun cleanTitle(s: String): String? =
    s.replace(SPACES, " ").trim().take(MAX_TITLE_LENGTH).dropLastWhile(Char::isHighSurrogate).ifEmpty { null }

// ---- 문자셋 ----

private val HEADER_CHARSET = Regex("charset\\s*=\\s*[\"']?([\\w:.\\-]+)", RegexOption.IGNORE_CASE)
private val META_CHARSET = Regex("<meta\\b[^>]*?\\bcharset\\s*=\\s*[\"']?\\s*([\\w:.\\-]+)", RegexOption.IGNORE_CASE)
private const val META_SCAN_BYTES = 8192

/** 응답 헤더, 문서의 meta, UTF-8 순서로 문자셋을 정한다. */
internal fun decodeHtml(bytes: ByteArray, contentType: String): String {
    val charset = HEADER_CHARSET.find(contentType)?.let { charsetOrNull(it.groupValues[1]) }
        ?: META_CHARSET.find(String(bytes, 0, minOf(bytes.size, META_SCAN_BYTES), Charsets.ISO_8859_1))
            ?.let { charsetOrNull(it.groupValues[1]) }
        ?: Charsets.UTF_8
    return String(bytes, charset)
}

private fun charsetOrNull(name: String): Charset? = runCatching {
    when (name.lowercase()) {
        // 브라우저처럼 확장 완성형으로 읽는다.
        "euc-kr", "euc_kr", "ks_c_5601-1987", "ksc5601", "ks_c_5601", "cp949" -> Charset.forName("windows-949")
        else -> Charset.forName(name)
    }
}.getOrNull()

// ---- 가져오기 ----

internal const val MAX_IMAGE_BYTES = 8 * 1024 * 1024

/**
 * 페이지의 제목과 대표 이미지 주소를 가져온다. HTML 페이지가 아니면 null.
 * @throws IOException 다시 시도하면 될 수도 있는 오류
 */
internal fun fetchPage(url: String): PageInfo? = get(url, "text/html,application/xhtml+xml") { connection, type ->
    if (type.substringBefore(';').trim().lowercase() !in HTML_TYPES) return@get null
    val page = parsePage(decodeHtml(connection.inputStream.use { readLimited(it, MAX_PAGE_BYTES) }, type))
    page.copy(imageUrl = page.imageUrl?.let { httpUrlOrNull(connection.url, it)?.toString() })
}

/**
 * 이미지 파일을 가져온다. 이미지가 아니거나 너무 크면 null.
 * @throws IOException 다시 시도하면 될 수도 있는 오류
 */
internal fun fetchImage(url: String): ByteArray? = get(url, "image/*") { connection, type ->
    if (!type.trim().startsWith("image/", ignoreCase = true)) return@get null
    connection.inputStream.use { readLimited(it, MAX_IMAGE_BYTES + 1) }.takeIf { it.size <= MAX_IMAGE_BYTES }
}

private fun <T> get(url: String, accept: String, read: (HttpURLConnection, String) -> T?): T? {
    var next = httpUrlOrNull(null, url)
    repeat(MAX_REDIRECTS + 1) {
        val current = next ?: return null
        val connection = current.openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MS
            connection.readTimeout = TIMEOUT_MS
            // 기본 동작은 http와 https 사이를 넘어가지 않아서 직접 따라간다.
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 10; Mobile) Sink/1.0")
            connection.setRequestProperty("Accept", accept)
            when (val status = connection.responseCode) {
                in 200..299 -> return read(connection, connection.contentType ?: return null)
                301, 302, 303, 307, 308 ->
                    next = connection.getHeaderField("Location")?.let { httpUrlOrNull(current, it) }
                408, 429, in 500..599 -> throw IOException("HTTP $status")
                else -> return null
            }
        } finally {
            connection.disconnect()
        }
    }
    return null
}

private val HTML_TYPES = setOf("text/html", "application/xhtml+xml")

/** 한글 도메인과 경로를 전송할 수 있는 형태로 바꾼다. http/https가 아니거나 잘못된 주소면 null. */
private fun httpUrlOrNull(base: URL?, spec: String): URL? = try {
    URL(base, spec.trim()).takeIf { it.protocol == "http" || it.protocol == "https" }?.let {
        URL(it.protocol, IDN.toASCII(it.host), it.port, Uri.encode(it.file, "%/:?#[]@!$&'()*+,;="))
    }
} catch (_: MalformedURLException) {
    null
} catch (_: IllegalArgumentException) {
    null
}

private fun readLimited(input: InputStream, limit: Int): ByteArray {
    val out = ByteArrayOutputStream()
    val buffer = ByteArray(16 * 1024)
    val start = System.nanoTime()
    while (out.size() < limit) {
        val n = input.read(buffer, 0, minOf(buffer.size, limit - out.size()))
        if (n < 0) break
        out.write(buffer, 0, n)
        if (System.nanoTime() - start > MAX_READ_NANOS) throw IOException("너무 느린 응답")
    }
    return out.toByteArray()
}
