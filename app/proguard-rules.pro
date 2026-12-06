# MahVPN / Xray — keep native JNI surface intact (Play Protect / packed-code false positives)
-keep class ir.mahvpn.app.vpn.** { *; }
-keep class ir.mahvpn.app.config.** { *; }
-keep class libv2ray.** { *; }
-keep class libxray.** { *; }
-keep class go.** { *; }
-dontwarn libv2ray.**
-dontwarn libxray.**
-dontwarn go.**
