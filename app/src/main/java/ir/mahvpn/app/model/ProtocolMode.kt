package ir.mahvpn.app.model

/**
 * Connection method selected by the user. Every mode runs on the same
 * Xray core; the modes differ in where their configs come from:
 *
 * GENERAL    — the built-in subscription of share links (vless/vmess/…)
 * MASQUE     — Cloudflare WARP over MASQUE with a personal registration
 * LANTERN    — a small public feed of ss/hysteria2 links
 * SERVERLESS — "Serverless for Iran": full serverless Xray configs
 * MITM       — "MITM-DomainFronting": full domain-fronting Xray configs
 *
 * SERVERLESS and MITM configs are complete configs with their own
 * routing; per the projects' own notes they must NOT be ping-tested
 * (test results say nothing about whether they work), they cannot open
 * Telegram or sanction-blocked sites, and the user is shown a warning
 * when picking them.
 */
enum class ProtocolMode(
    val id: String,
    val titleFa: String,
    val subtitleFa: String
) {
    GENERAL(
        "GENERAL",
        "عمومی",
        "کانفیگ‌هایی که خودتان اضافه کرده‌اید"
    ),
    AETHER(
        "AETHER",
        "ایتر",
        "کانفیگ Aether را خودتان بسازید؛ MASQUE و سایفون"
    ),
    MASQUE(
        "MASQUE",
        "ماسک",
        "اتصال WARP کلادفلر با پروتکل MASQUE و حساب شخصی"
    ),
    LANTERN(
        "LANTERN",
        "لنترن",
        "فید سبک کانفیگ‌های آماده برای شبکه‌های سخت"
    ),
    MIMET(
        "MIMET",
        "میمت / Fake SNI",
        "جایگزینی SNI و Host کانفیگ با دامنهٔ تمیز دلخواه"
    ),
    SERVERLESS(
        "SERVERLESS",
        "سرورلس ایران",
        "دسترسی مستقیم و بدون واسطه به وب‌سایت‌ها"
    ),
    MITM(
        "MITM",
        "دامنه‌پوشانی MITM",
        "کامل‌تر از سرورلس؛ روی اندروید فقط در مرورگرها"
    );

    /** Full-config feeds whose servers are never ping-tested or filtered. */
    val isFullConfigFeed: Boolean
        get() = this == SERVERLESS || this == MITM

    /** Modes that must show the user a warning before being selected. */
    val needsWarning: Boolean
        get() = isFullConfigFeed || this == MIMET

    companion object {
        fun fromId(id: String?): ProtocolMode =
            entries.firstOrNull { it.id == id } ?: GENERAL
    }
}
