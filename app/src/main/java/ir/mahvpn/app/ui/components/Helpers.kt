package ir.mahvpn.app.ui.components

/**
 * Utility helpers for clean, emoji-free display of server names and locations.
 */

fun extractCountryCode(name: String): String? {
    // Look for common patterns like [NL], (DE), NL-, etc.
    val patterns = listOf(
        Regex("""\[([A-Z]{2})\]"""),
        Regex("""\(([A-Z]{2})\)"""),
        Regex("""^([A-Z]{2})[-_\s]"""),
        Regex("""\b([A-Z]{2})\b""")
    )
    for (p in patterns) {
        val m = p.find(name)
        if (m != null) return m.groupValues[1]
    }
    return null
}

fun cleanServerName(name: String): String {
    var n = name.trim()
    // Remove common noise
    n = n.replace(Regex("""\[.*?\]"""), "")
    n = n.replace(Regex("""\(.*?\)"""), "")
    n = n.replace("DailyCfg", "")
    if ("┇" in n) n = n.substringAfterLast("┇").trim()
    if ("|" in n) n = n.substringAfterLast("|").trim()
    n = n.replace(Regex("""\s{2,}"""), " ").trim()
    return n.ifBlank { name }
}

fun formatDuration(ms: Long): String {
    if (ms <= 0) return "00:00"
    val totalSec = ms / 1000
    val h = totalSec / 3600
    val m = (totalSec % 3600) / 60
    val s = totalSec % 60
    return if (h > 0) String.format("%d:%02d:%02d", h, m, s)
    else String.format("%02d:%02d", m, s)
}

fun formatBytes(bytes: Long): String {
    if (bytes < 1024) return "$bytes B"
    val units = listOf("KB", "MB", "GB", "TB")
    var value = bytes.toDouble()
    var unit = "B"
    for (u in units) {
        value /= 1024.0
        unit = u
        if (value < 1024) break
    }
    return String.format("%.1f %s", value, unit)
}

fun formatSpeed(bps: Long): String = "${formatBytes(bps)}/s"

/** Regional-indicator flag for an ISO country code ("DE" -> flag). */
fun countryFlag(code: String): String {
    val cc = code.trim().uppercase()
    if (cc.length != 2 || !cc.all { it in 'A'..'Z' }) return ""
    val base = 0x1F1E6
    val sb = StringBuilder()
    for (ch in cc) {
        sb.appendCodePoint(base + (ch - 'A'))
    }
    return sb.toString()
}
