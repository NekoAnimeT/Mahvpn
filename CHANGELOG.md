# Changelog

## 2.2.0 — "Moonlight" UI redesign

- New midnight/pearl palettes with a mint→violet aurora accent (light + dark)
- New motion toolkit (Motion.kt): drifting aurora backdrop, staggered entrances, shimmer skeletons, pulsing status dot
- PowerDial rebuilt: 60-tick instrument ring, counter-rotating gradient comets while connecting, breathing halo + expanding ripples + slow gradient ring when connected, gradient orb button
- Home: status pill with pulse dot, animated titles/speed values, live traffic chart (smoothed gradient area + upload line), staggered section entrances
- Bottom nav: spring-sliding gradient pill (RTL-aware) with bouncy icon settle
- Splash: aurora backdrop, expanding rings, spring logo settle, gradient brand text, breathing dots, soft exit
- Servers: shimmer skeletons, spinning refresh icon, staggered card entrances, gradient flag tiles
- Protocols/Settings: gradient selection borders, spring check badge, animated expand/collapse panels, press-scale buttons, animated theme chips
- No changes to VPN logic, protocols, ping, stats or settings behavior

## 2.1.1 — Merge of Amir's serverless build onto 2.1.0

- New MIMET mode (Fake SNI): replaces the selected config's TLS SNI and transport Host with a user-entered clean domain (set in the Protocols tab); selecting it shows a warning first
- Serverless list gains a permanent on-device entry "Freedom + Fragment" (locally built serverless config, no feed needed)
- PowerDial: haptic feedback and press-scale polish
- Note: Amir's zip was based on the older v2.0.1 tree; it was merged onto v2.1.0 instead of replacing it, so the v2.1.0 rework and the CI build fixes are preserved

## 2.1.0 — Protocol modes rework

### Modes
- Modes are now: General · MASQUE · Lantern · Serverless-for-Iran · MITM-DomainFronting (Psiphon and the old fragment "Mask" mode removed)
- Lantern uses its own feed of ss/hysteria2 links; hysteria2 share links are now parsed
- Serverless and MITM are full-config JSON feeds (fragA / fragB / oob variants); selecting either shows a warning (no Telegram or sanction-blocked sites, no ping tests, fragA = Irancell, oob = Hamrah Aval; MITM is browser-only on Android and needs a certificate for full effect) and their configs are never ping-tested or filtered
- MASQUE config no longer appears in the server list; in MASQUE mode it is the connection itself, and creating the personal MASQUE account shows the user a notice

### Fixes & cleanup
- Server ping is now measured through the Xray core (TCP fallback)
- Fragment is off by default and never switched on automatically (one-time reset for existing installs)
- Connected Home shows the exit location's flag, city and country
- Removed: cultural background picker, manual config add in Settings, and all references to other VPN apps
- DESIGN.md synced with the v2 palette

## 2.0.1 — Protocols scaffold

- Protocol modes screen (General / Mask / Psiphon / Lantern placeholders)
- HomeScreen split out of MainActivity; manifest queries for the split-tunnel app list; usesCleartextTraffic=false

## 2.0.0-alpha — Foundation

### Core & system
- Live silent notification with ↓/↑ speeds + total traffic + disconnect action
- Quick Settings Tile (`MahVpnTileService`) — toggle from system shade
- Screen-off pauses aggressive notification updates (battery)
- Release minify + resource shrink enabled
- ProGuard keep rules for Xray / VPN service

### UI
- Cinematic splash (user Persepolis art, 3s zoom + title animation)
- Iranian dual theme (turquoise / gold / limestone / lapis) — no neon
- Floating 4-tab bottom nav (اتصال · سرورها · مسیریابی · تنظیمات)
- Routing screen scaffold (Iran smart mode + split-tunnel info)
- Heritage cultural backgrounds selectable in Settings

### Still planned (next iterations)
- Full MainActivity split into Home/Servers/Routing/Settings screens
- XHTTP + Reality parser hardening + smart failover
- Warp-on-Warp chain
- GeoAssets WorkManager auto-update
- Biometric app lock + EncryptedSharedPreferences
- QR scanner + clipboard import banner
- Live sparkline traffic chart
