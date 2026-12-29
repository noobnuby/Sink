package com.noobnuby.sink.share

private const val STOP = "\\s\\u00a0\\u200b-\\u200f\\u2028\\u2029\\u2060\\u3000\\ufeff<>\"“”‘’「」『』《》〈〉"

private val URL = Regex("(https?)://([^$STOP/?#()\\[\\]\\{\\},;!']+)([/?#][^$STOP]*)?", RegexOption.IGNORE_CASE)

/** `a.com보세요`처럼 도메인 끝에 바로 붙은 한글. */
private val KOREAN_AFTER_DOMAIN = Regex("(\\.[a-z]{2,})[가-힣]+$", RegexOption.IGNORE_CASE)

/** 한글이 아닌 글자 뒤에 붙은 조사만 뺀다. `/wiki/서울`이나 `/글-제목은`은 주소의 일부로 본다. */
private val PARTICLE = Regex(
    "(?<=[^가-힣\\-_=&+%.])(?:을|를|은|는|이|가|의|도|만|과|와|랑|이랑|하고|에|에는|에도|에서|에서는|에서도|에게|한테|께서|" +
        "로|으로|로는|으로는|까지|부터|보다|처럼|나|이나|라고|이라고|이고|이다|야|이야|요|임|입니다|이에요|예요)$",
)

/** `/wiki/이`처럼 경로 한 칸이 통째로 한글인 끝부분. */
private val KOREAN_SEGMENT = Regex("/[가-힣]+$")

private const val CLOSERS = ")]}"
private const val OPENERS = "([{"

/** 글에서 첫 http/https 주소를 찾는다. 주소 뒤에 붙은 문장부호와 한글 조사는 뺀다. */
fun extractUrl(text: String): String? = URL.findAll(text).firstNotNullOfOrNull { match ->
    val (scheme, host, rest) = match.destructured
    val address = if (rest.isEmpty()) host.replace(KOREAN_AFTER_DOMAIN, "$1") else host + rest
    // 주소로 줄이 끝나면 `/wiki/이`의 `이`는 조사가 아니라 주소다. `/를 봐`처럼 말이 이어지면 조사로 본다.
    val endsLine = text.substring(match.range.last + 1).substringBefore('\n').isBlank()
    trimTail(cutAtUnmatchedCloser(address), keepKoreanSegment = endsLine)
        .takeIf { it.substringBefore('/').any(Char::isLetterOrDigit) }
        ?.let { "${scheme.lowercase()}://$it" }
}

private fun cutAtUnmatchedCloser(s: String): String {
    val open = IntArray(CLOSERS.length)
    s.forEachIndexed { i, c ->
        val opener = OPENERS.indexOf(c)
        val closer = CLOSERS.indexOf(c)
        if (opener >= 0) open[opener]++
        if (closer >= 0 && --open[closer] < 0) return s.substring(0, i)
    }
    return s
}

private fun trimTail(s: String, keepKoreanSegment: Boolean): String {
    var current = s
    while (true) {
        val trimmed = current
            .trimEnd { it in ".,;:!?'…·。，、！？：；）】*~([{" || it in 'ㄱ'..'ㅣ' }
        val next =
            if (keepKoreanSegment && KOREAN_SEGMENT.containsMatchIn(trimmed)) trimmed else trimmed.replace(PARTICLE, "")
        if (next == current) return current
        current = next
    }
}
