# Protocol modes

| Mode | Engine | Status |
|------|--------|--------|
| GENERAL | Xray (libXray.aar) | Full |
| MASK | Xray + TLS Fragment | Full (forces fragment) |
| PSIPHON | psiphon-tunnel-core | UI ready — drop AAR in app/libs to enable |
| LANTERN | Lantern flashlight/radiance | UI ready — needs native core |

Psiphon/Lantern cannot run inside Xray. MSN-GUARD embeds separate engines.
