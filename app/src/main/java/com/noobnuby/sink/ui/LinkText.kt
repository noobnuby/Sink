package com.noobnuby.sink.ui

import android.content.res.Resources
import androidx.core.net.toUri
import com.noobnuby.sink.R
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

internal fun hostOf(url: String): String =
    url.toUri().host?.removePrefix("www.")?.takeIf { it.isNotEmpty() } ?: url

internal fun savedDateText(
    resources: Resources,
    savedAt: Long,
    today: LocalDate,
    zone: ZoneId = ZoneId.systemDefault(),
): String {
    val date = Instant.ofEpochMilli(savedAt).atZone(zone).toLocalDate()
    val days = ChronoUnit.DAYS.between(date, today)
    return when {
        // 저장한 뒤 기기 시계를 되돌리면 음수가 될 수 있다.
        days <= 0 -> resources.getString(R.string.ui_today)
        days == 1L -> resources.getString(R.string.ui_yesterday)
        days < 7 -> resources.getString(R.string.ui_days_ago, days.toInt())
        else -> {
            val pattern = if (date.year == today.year) R.string.ui_date_this_year else R.string.ui_date_other_year
            date.format(DateTimeFormatter.ofPattern(resources.getString(pattern)))
        }
    }
}
