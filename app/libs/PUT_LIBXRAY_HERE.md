# Put libXray.aar here

MahVPN's core is **Xray-core**, shipped to Android as an AAR by the
AndroidLibXrayLite project (the same library v2rayNG uses). It is not on
Maven Central, so it is not committed to this repo.

1. Download `libXray.aar` from
   https://github.com/2dust/AndroidLibXrayLite/releases
2. Save it in this folder as `libXray.aar` (next to this file).
3. Build as usual — `app/build.gradle.kts` already depends on
   `files("libs/libXray.aar")`.

The only code that touches the library directly is
`app/src/main/java/ir/mahvpn/app/vpn/XrayEngine.kt` (`LibXrayEngine`);
if a future AAR changes an API signature, that is the file to adjust.

Notes:
- The default config MahVPN generates uses no geo routing rules, so
  `geoip.dat` / `geosite.dat` assets are not required. If you add rules
  that reference them, ship the .dat files in `app/src/main/assets/`.
- The AAR ships under its own license (see the AndroidLibXrayLite repo);
  MahVPN's own code is MIT (see the repo LICENSE). Check the AAR's terms
  before distributing combined binaries.
