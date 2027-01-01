#!/usr/bin/env bash
# Build the Aether core (patterniha/Aether, AGPL-3.0) and the Psiphon
# tunnel core it launches, for every ABI MahVPN ships, and stage them
# as native libraries so Android extracts them executable:
#   app/src/main/jniLibs/<abi>/libaether.so
#   app/src/main/jniLibs/<abi>/libpsiphon-tunnel-core.so
# Runs in GitHub Actions (ubuntu, NDK + Rust + Go preinstalled there).
set -euo pipefail

AETHER_REPO="https://github.com/patterniha/Aether.git"
AETHER_COMMIT="84b2eb3c1a7d8f6135c5b1d40bb71baa0ecfaa6c"
API_LEVEL=29
ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
WORK="${RUNNER_TEMP:-/tmp}/aether-src"
JNI="$ROOT/app/src/main/jniLibs"

: "${NDK_HOME:?NDK_HOME must point at the Android NDK}"
TOOLCHAIN="$NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/bin"
SYSROOT="$NDK_HOME/toolchains/llvm/prebuilt/linux-x86_64/sysroot"

if [ ! -d "$WORK/.git" ]; then
  git clone --filter=blob:none "$AETHER_REPO" "$WORK"
fi
git -C "$WORK" fetch --depth 1 origin "$AETHER_COMMIT"
git -C "$WORK" checkout -q "$AETHER_COMMIT"

# License texts shipped inside the APK (assets/licenses).
mkdir -p "$ROOT/app/src/main/assets/licenses"
cp "$WORK/LICENSE" "$ROOT/app/src/main/assets/licenses/AETHER-AGPL-3.0.txt"

build_abi() {
  local abi="$1" triple="$2" clang_target="$3" goarch="$4" goarm="${5:-}"
  local env_triple under_triple
  env_triple="$(echo "$triple" | tr 'a-z-' 'A-Z_')"
  under_triple="$(echo "$triple" | tr '-' '_')"

  rustup target add "$triple" >/dev/null 2>&1 || true
  echo "[aether] building core for $abi ($triple)"
  env \
    ANDROID_NDK_HOME="$NDK_HOME" \
    ANDROID_NDK_ROOT="$NDK_HOME" \
    "CARGO_TARGET_${env_triple}_LINKER=$TOOLCHAIN/$clang_target-clang" \
    "CARGO_TARGET_${env_triple}_RUSTFLAGS=-C link-arg=-Wl,-z,max-page-size=16384 -C link-arg=-Wl,-z,common-page-size=16384" \
    "CC_${under_triple}=$TOOLCHAIN/clang" \
    "CXX_${under_triple}=$TOOLCHAIN/clang++" \
    "CFLAGS_${under_triple}=--target=$clang_target" \
    "CXXFLAGS_${under_triple}=--target=$clang_target" \
    "AR_${under_triple}=$TOOLCHAIN/llvm-ar" \
    "BINDGEN_EXTRA_CLANG_ARGS_${under_triple}=--target=$clang_target --sysroot=$SYSROOT" \
    "BORING_BSSL_RUST_CPPLIB_${under_triple}=static:-bundle=c++" \
    cargo build --release --locked --features tor \
      --manifest-path "$WORK/aether/Cargo.toml" \
      --target "$triple" --bin aether

  local produced="$WORK/aether/target/$triple/release/aether"
  test -f "$produced"
  # The core runs as a program; it must not need libc++_shared.so,
  # which Android does not ship.
  if "$TOOLCHAIN/llvm-readelf" -d "$produced" | grep -q 'libc++_shared'; then
    echo "core for $abi needs libc++_shared.so" >&2; exit 1
  fi
  mkdir -p "$JNI/$abi"
  cp "$produced" "$JNI/$abi/libaether.so"

  echo "[psiphon] building tunnel core for $abi (linux/$goarch)"
  local stage
  stage="$(mktemp -d)"
  bash "$WORK/psiphon-build.sh" linux "$goarch" "$stage" "$goarm" \
    "$ROOT/app/src/main/assets/licenses"
  cp "$stage/psiphon-tunnel-core" "$JNI/$abi/libpsiphon-tunnel-core.so"
  ls -la "$JNI/$abi"
}

build_abi arm64-v8a   aarch64-linux-android   aarch64-linux-android$API_LEVEL   arm64
build_abi armeabi-v7a armv7-linux-androideabi armv7a-linux-androideabi$API_LEVEL arm 7
build_abi x86_64      x86_64-linux-android    x86_64-linux-android$API_LEVEL    amd64

echo "[aether] staged all ABIs"
