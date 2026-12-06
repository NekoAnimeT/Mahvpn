# Protocol modes

All modes run on the same Xray core (libXray). They differ in where
their configs come from.

| Mode | Source | Status |
|------|--------|--------|
| GENERAL | Built-in subscription of share links | Full |
| MASQUE | Cloudflare WARP over MASQUE, personal on-device registration | Full |
| LANTERN | Public feed of ss / hysteria2 links (`config?format=links`) | Full |
| SERVERLESS | Serverless-for-Iran full configs (JSON array feed) | Full |
| MITM | MITM-DomainFronting full configs (JSON array feed) | Full |

Notes:

- MASQUE's config no longer appears in the server list; in MASQUE mode
  it is the connection itself. Creating the personal account shows the
  user a notice.
- SERVERLESS and MITM configs are complete Xray configs with their own
  routing/DNS. They are never ping-tested and never filtered: their
  projects state that test results do not indicate whether they work.
  They cannot open Telegram or sanction-blocked sites; selecting either
  mode shows the user a warning first. `fragA` targets Irancell's
  firewall, `oob` targets Hamrah Aval's. MITM additionally only works
  in browsers on Android and needs a one-time certificate install for
  full effect.
- Server delay for GENERAL/LANTERN is measured through the Xray core
  itself (throwaway core instance per config), with a TCP fallback.
- Interface honesty rule: the UI must never claim a protocol is in use
  when it is not actually running.
