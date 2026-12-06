# Changelog

## 1.3.0 — 2026-12-06

- **The geosite rule was the bug all along**: `geosite:ir` does not
  exist in any standard geosite.dat (verified by parsing the bundled
  file, Loyalsoldier's and v2fly's — the loader's "EOF" meant "code not
  found"). The Iran rule now uses `geosite:category-ir`, and connect-time
  finalization rewrites the bad code in older saved configs.
- **allowInsecure is gone**: Xray v26 removed the field and rejects any
  config carrying it. The parser no longer emits it, a connect-time
  sanitizer strips it from saved/imported configs, and WARP pins the
  edge certificate with `pinnedPeerCertSha256` instead.
- **WARP auto-registration**: first connect to the built-in MASQUE entry
  creates a personal device registration on the phone (key never leaves
  the device; edge SPKI + cert hash pinned).
- **"VPN won't turn off" fixed**: a synchronous user-stop flag plus a
  session generation counter keep the watchdog from resurrecting
  sessions the user ended. The notification gains a Disconnect action.
- **Auto-fallback**: a failed connection automatically tries the next
  fastest alive server (up to 3 attempts) with an on-screen notice.
- **Server health badges**: servers show their last proven-good
  connection time ("آخرین اتصال موفق").
- **Retry button** next to connection errors on the Home screen.

## 1.2.0 — 2026-12-06

- **Geo databases, fixed for good**: geoip/geosite are now extracted
  atomically (temp file + verified byte count + rename) with a size
  marker, and re-copied automatically when damaged. (v1.1.0's plain copy
  could leave a truncated geosite.dat behind; every config then failed
  with "EOF".)
- **A geo rule can never kill a config again**: rules are only added —
  and, at connect time, only kept — when their database is usable.
- **Connection phases**: the Home screen shows the live phase
  (connecting → tunnel → final check) instead of a silent button.
- **Diagnostics card** (Settings): geo database health, self-test
  verdict, rolling core/service log, and a one-tap copyable report.
- **Personal WARP registration**: create your own Cloudflare WARP
  device for the MASQUE entry right on the phone (key never leaves the
  device); the edge's real public key is read from the endpoint and
  pinned, replacing the insecure fallback for personal registrations.
- **Fragment toggle**: MahsaNG-style FinalMask TCP fragmentation for
  TLS/Reality handshakes (Settings → Advanced).
- **Kill switch + auto-reconnect**: optional block-all TUN on
  unexpected drops, session restore after process death and reboot.
- **Per-app split tunneling**: choose apps that bypass the VPN.
- **UI polish**: live traffic sparkline, signal bars on ping badges,
  skeleton placeholders while the server list loads.

## 1.1.0 — Tunnel Fix + WARP over MASQUE

### Fixes
- Critical: geoip.dat / geosite.dat are now extracted from the app assets
  into the core's data directory before the core starts. Without them,
  every config using the Iran routing rules failed to parse
  ("failed to open geoip.dat") and the tunnel never started.
- The TUN inbound now declares its gateway (10.0.0.1/30), matching the
  address VpnService assigns (10.0.0.2), so the core's TUN stack has a
  local address to answer packets with.
- The connection self-test line now honestly reads «پروکسی برقرار است»
  (it verifies the proxy path through the local SOCKS inbound; the real
  TUN test is opening a site in the browser).

### New
- Built-in **Cloudflare WARP over MASQUE** server (Xray's native masque
  outbound, CONNECT-IP / RFC 9484, HTTP/2 over TCP 443), pinned at the
  top of the server list as «اتصال داخلی». The WARP device registration
  was created for MahVPN via Cloudflare's registration API with a P-256
  key enrolled as tunnel_type=masque (same flow as the open-source
  `usque` client). MASQUE runs inside HTTPS, so it is suited to networks
  where UDP is throttled or blocked.

## 1.0.0 — Premium Redesign (Heavy Update)

### Design System
- Complete switch to ultra-modern dark theme (deep charcoal, soft elevated surfaces)
- New refined color palette — muted sage accent, no neon, no electronic glow
- Soft glass-style cards with deeper, more premium shadows
- Improved spacing, hierarchy and visual rhythm throughout

### Animations
- Completely rewritten PowerDial with:
  - Soft breathing halo
  - Slowly rotating dashed accent ring
  - Secondary inner ring
  - Elegant particle burst on connect
  - Spring-based scale feedback
- Smoother status transitions
- Refined bottom navigation selection animation

### UI / UX
- Removed all emoji usage (country codes only)
- Cleaner server cards and summary card
- Polished empty / loading / error states
- Better contrast and readability in dark mode
- Floating soft bottom navigation bar

### Architecture
- New modular UI components package:
  - `ui/components/PowerDial.kt`
  - `ui/components/GlassCard.kt`
  - `ui/components/BottomNav.kt`
  - `ui/components/Helpers.kt`
- Cleaner separation of design tokens in Theme.kt

### Other
- Version bumped to 1.0.0
- Updated README with design philosophy
- Launcher background updated to match dark theme

## 0.9.0
- Previous release with light/porcelain theme experiments
