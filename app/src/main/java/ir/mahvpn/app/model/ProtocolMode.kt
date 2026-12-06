package ir.mahvpn.app.model

/**
 * Connection method selected by the user.
 *
 * GENERAL  — own subscription / Xray share links (vmess, vless, trojan, ss)
 * MASK     — same Xray path with anti-DPI Fragment (FinalMask-style) forced on
 * PSIPHON  — Psiphon tunnel-core (separate native engine; UI ready, core optional)
 * LANTERN  — Lantern / flashlight-style circumvention (separate engine; UI ready)
 *
 * Psiphon and Lantern are NOT Xray protocols. Full native integration needs
 * their AAR/SO binaries (like MSN-GUARD). Until those libs are dropped in
 * app/libs/, selecting them shows a clear status and does not fake a tunnel.
 */
enum class ProtocolMode(
    val id: String,
    val titleFa: String,
    val subtitleFa: String
) {
    GENERAL(
        "GENERAL",
        "عمومی",
        "اشتراک و لینک‌های VLESS / VMess / Trojan / SS"
    ),
    MASK(
        "MASK",
        "ماسک",
        "همان Xray با تکه‌تکه TLS برای عبور از فیلتر"
    ),
    PSIPHON(
        "PSIPHON",
        "سایفون",
        "تونل مقاوم Psiphon با انتخاب خودکار مسیر"
    ),
    LANTERN(
        "LANTERN",
        "لنترن",
        "مسیرهای مقاوم Lantern برای شبکه‌های سخت"
    );

    companion object {
        fun fromId(id: String?): ProtocolMode =
            entries.firstOrNull { it.id == id } ?: GENERAL
    }
}
