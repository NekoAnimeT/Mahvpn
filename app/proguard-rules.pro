# MahVPN ProGuard rules (release builds currently ship unminified).

# MahVPN / Xray
-keep class ir.mahvpn.app.vpn.** { *; }
-keep class ir.mahvpn.app.config.** { *; }
-keep class libv2ray.** { *; }
-keep class go.** { *; }
-dontwarn libv2ray.**
-dontwarn go.**
