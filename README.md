# MahVPN

A free and open-source Android VPN client powered by **Xray-core**, featuring a
premium ultra-modern dark UI with refined animations. Built from scratch in
Kotlin + Jetpack Compose.

Paste a share link (`vmess://`, `vless://`, `trojan://`) or a full Xray JSON
config, tap the power button, and the tunnel runs in a foreground `VpnService`.
No accounts, no tracking, no ads — your config never leaves your device.

> MahVPN is a **client only**. You bring your own server/config; the app
> ships no servers and no built-in configs.

## Design (v1.0 — Premium Redesign)

- **Ultra-modern dark theme** — deep charcoal surfaces, soft elevated cards,
  one muted sage accent. No neon, no electronic glow, no gimmicks.
- **Refined micro-animations** — breathing halo, slowly rotating dashed ring,
  soft particle burst on connect, spring-based scale feedback.
- **Clean Persian typography** (Vazirmatn) with perfect RTL support.
- **No emojis** — country codes and clean text labels only.
- Floating soft bottom navigation with subtle selection animation.
- Glass-style cards with soft depth and precise spacing.

## Features

- Xray-core engine (via AndroidLibXrayLite's `libXray.aar`)
- Import `vmess://`, `vless://` and related links (incl. Reality) or raw JSON
- Live tunnel statistics (ping, download / upload speed, session traffic)
- Automatic subscription refresh + parallel server ping + geo lookup
- Auto-select fastest alive server
- Foreground service with ongoing status notification
- Config stored on-device only (DataStore)
- Completely free, no registration required

## Build

Requirements: Android Studio (or JDK 17 + Android SDK 34), plus the Xray
AAR — download `libXray.aar` from
https://github.com/2dust/AndroidLibXrayLite/releases and put it in
`app/libs/` (see `app/libs/PUT_LIBXRAY_HERE.md`).

```bash
git clone <this repo>
cd Mahvpn-main
# Open in Android Studio or:
./gradlew assembleDebug
```

## Tech

- Kotlin + Jetpack Compose (Material 3)
- Custom premium dark design system
- Core: Xray (AndroidLibXrayLite AAR)
- Min SDK 24, target SDK 34

## License

MahVPN's own code is MIT — see [LICENSE](LICENSE). The Xray AAR is
distributed under its own license (see the AndroidLibXrayLite project).

## Privacy

- No logs, no analytics, no accounts.
- Open source end to end.
- Only permissions a VPN client needs are requested.

## Release signing (Play Protect)

```bash
keytool -genkey -v -keystore app/mahvpn-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias mahvpn
export MAHVPN_STORE_PASSWORD=...
export MAHVPN_KEY_ALIAS=mahvpn
export MAHVPN_KEY_PASSWORD=...
./gradlew assembleRelease
```

Never commit the `.jks` file. Manifest avoids `QUERY_ALL_PACKAGES` / `REQUEST_INSTALL_PACKAGES`.
