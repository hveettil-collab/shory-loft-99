package app.marigold.demo.data

import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

object Money {
    /** 12345678 paise -> "1,23,456" and "78", using Indian digit grouping. */
    fun parts(paise: Long): Pair<String, String> {
        val rupees = (paise / 100).toString()
        val grouped = if (rupees.length <= 3) rupees else {
            val head = rupees.dropLast(3).reversed().chunked(2).joinToString(",").reversed()
            "$head,${rupees.takeLast(3)}"
        }
        return grouped to (paise % 100).toString().padStart(2, '0')
    }

    fun format(paise: Long): String = parts(paise).let { (r, p) -> "₹$r.$p" }

    /** Parses what the customer typed. Returns null for anything that isn't a valid amount. */
    fun parse(input: String): Long? {
        if (!Regex("^\\d{1,9}(\\.\\d{0,2})?$").matches(input)) return null
        val (rupees, paise) = (input.split(".") + "").let { it[0] to it[1] }
        return rupees.toLong() * 100 + paise.padEnd(2, '0').toLong()
    }
}

object Dates {
    private val stamp = DateTimeFormatter.ofPattern("d MMM yyyy, h:mm a", Locale.ENGLISH)
    private val day = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH)
    private val time = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH)

    fun stamp(ms: Long, zone: ZoneId): String = stamp.format(Instant.ofEpochMilli(ms).atZone(zone))
    fun time(ms: Long, zone: ZoneId): String = time.format(Instant.ofEpochMilli(ms).atZone(zone))

    fun day(ms: Long, now: Long, zone: ZoneId): String {
        val date = Instant.ofEpochMilli(ms).atZone(zone).toLocalDate()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        return when (date) {
            today -> "Today"
            today.minusDays(1) -> "Yesterday"
            today.plusDays(1) -> "Tomorrow"
            else -> day.format(date)
        }
    }

    fun greeting(ms: Long, zone: ZoneId): String = when (Instant.ofEpochMilli(ms).atZone(zone).hour) {
        in 5..11 -> "Good morning"
        in 12..16 -> "Good afternoon"
        else -> "Good evening"
    }
}
