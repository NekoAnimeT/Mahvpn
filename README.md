# MahVPN

A free and open-source Android VPN client powered by **Xray-core**, with a
minimal dark UI and live tunnel statistics. Built from scratch in Kotlin.

Paste a share link (`vmess://`, `vless://`) or a full Xray JSON config, tap
the power button, and the tunnel runs in a foreground `VpnService`. No
accounts, no tracking, no ads — your config never leaves your device.

> MahVPN is a **client only**. You bring your own server/config; the app
> ships no servers and no built-in configs.

## Features (v0.2)

- Xray-core engine (via AndroidLibXrayLite's `libXray.aar`)
- Import `vmess://` and `vless://` links (incl. Reality) or raw JSON configs
- Minimal, chic dark theme — one accent color, one screen, one button
- **Live stats**, polled from the core every second:
  - Ping (delay through the tunnel)
  - Download / upload speed
  - Session traffic (↓ / ↑ totals)
- Foreground service with an ongoing status notification
- Config stored on-device only (DataStore)

## Roadmap

- Trojan and Shadowsocks link parsers
- QR-code import, multiple saved configs
- Routing rules (geoip/geosite), per-app split tunneling
- Kill switch (block connections without VPN)
- Total traffic across sessions

## Build

Requirements: Android Studio (or JDK 17 + Android SDK 34), plus the Xray
AAR — download `libXray.aar` from
<https://github.com/2dust/AndroidLibXrayLite/releases> and put it in
`app/libs/` (see `app/libs/PUT_LIBXRAY_HERE.md`). The only file that talks
to the library is `vpn/XrayEngine.kt`.

```bash
git clone <this repo>
cd mahvpn-android
# First open in Android Studio once so it generates the Gradle wrapper,
# or if you have Gradle installed:
gradle wrapper --gradle-version 8.7
./gradlew assembleDebug
```

Every push to `main` builds a debug APK in GitHub Actions
(see `.github/workflows/build.yml`).

## Tech

- Kotlin + Jetpack Compose (Material 3), custom dark theme
- Core: Xray (AndroidLibXrayLite AAR), stats via the core's stats API
- Min SDK 24, target SDK 34

## License

MahVPN's own code is MIT — see [LICENSE](LICENSE). The Xray AAR is
distributed under its own license (see the AndroidLibXrayLite project);
check its terms before distributing combined binaries. "Xray" is a
project of the XTLS community; this app is not affiliated with it.

## Security & privacy

- **No logs, no analytics, no accounts.** MahVPN collects nothing; the only
  network calls the app itself makes are to your subscription URL and to a
  geo-IP lookup for the server/exit location labels.
- **Open source end to end** — the client is MIT-licensed and the tunnel core
  is Xray (via AndroidLibXrayLite). Every release APK is built in public by
  the GitHub Actions workflow in this repo from the tagged source.
- **Signed releases** — release APKs are signed with the project's release
  key (kept outside this repo); every update carries the same signature, so
  Android can verify that an update really comes from this project.
- The app asks only for the permissions a VPN client needs: network access,
  the Android VPN service, and (on Android 13+) notifications for the
  foreground-service status.
