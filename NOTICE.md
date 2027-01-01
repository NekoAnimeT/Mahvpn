# Third-party components

MahVPN's own source code is MIT licensed (see LICENSE). The Aether
integration was written clean-room from the public `aether://` link
format and the Aether core's documented command-line flags; no PattNG
code was copied.

The APK bundles separate programs, each under its own license, run as
child processes:

- **Aether core** (patterniha/Aether, commit
  84b2eb3c1a7d8f6135c5b1d40bb71baa0ecfaa6c) — GNU AGPL-3.0.
  Source: https://github.com/patterniha/Aether
  License text ships in the APK at assets/licenses/AETHER-AGPL-3.0.txt.
- **Psiphon tunnel core** (built by Aether's psiphon-build.sh from the
  fork/commit it pins) — GPL-3.0; its license and third-party notices
  ship in the APK under assets/licenses/.
- **Xray core** via AndroidLibXrayLite — GPL-3.0 / MPL-2.0 components,
  as before.
