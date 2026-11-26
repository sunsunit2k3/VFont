#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")/.."
release=0
apk_abi=universal
checksum_name=SHA256SUMS.txt
app_build_dir=android/app/build
for option in "$@"; do
    case "$option" in
        --release) release=1 ;;
        --arm64)
            apk_abi=arm64-v8a
            app_build_dir=android/build/arm64-v8a/app
            ;;
        *) echo 'Usage: bash scripts/build.sh [--release] [--arm64]' >&2; exit 1 ;;
    esac
done
sdk="${ANDROID_HOME:-${ANDROID_SDK_ROOT:-}}"
if [[ -z "$sdk" ]]; then
    echo 'Set ANDROID_HOME to your Android SDK directory.' >&2
    exit 1
fi
case "$(uname -s)" in
    Linux) host=linux-x86_64 ;;
    Darwin) host=darwin-x86_64 ;;
    *) echo 'Use scripts/build.ps1 on Windows.' >&2; exit 1 ;;
esac
toolchain="$sdk/ndk/28.2.13676358/toolchains/llvm/prebuilt/$host/bin"
[[ -x "$toolchain/aarch64-linux-android31-clang" ]] || { echo 'Install Android NDK 28.2.13676358.' >&2; exit 1; }
printf -v CARGO_ENCODED_RUSTFLAGS '%s\x1f' '-C' 'link-arg=-Wl,-z,max-page-size=16384' \
    "--remap-path-prefix=$PWD=." "--remap-path-prefix=${CARGO_HOME:-$HOME/.cargo}=cargo"
export CARGO_ENCODED_RUSTFLAGS=${CARGO_ENCODED_RUSTFLAGS%$'\x1f'}
while read -r target abi compiler; do
    [[ "$apk_abi" == universal || "$apk_abi" == "$abi" ]] || continue
    target_key=${target//-/_}
    target_upper=$(printf '%s' "$target_key" | tr '[:lower:]' '[:upper:]')
    export "CARGO_TARGET_${target_upper}_LINKER=$toolchain/${compiler}31-clang"
    export "CC_${target_key}=$toolchain/${compiler}31-clang"
    export "AR_${target_key}=$toolchain/llvm-ar"
    cargo build --locked --release --target "$target"
    mkdir -p "android/app/src/main/jniLibs/$abi"
    cp "target/$target/release/libfontlab.so" "android/app/src/main/jniLibs/$abi/"
done <<'ARCHITECTURES'
aarch64-linux-android arm64-v8a aarch64-linux-android
armv7-linux-androideabi armeabi-v7a armv7a-linux-androideabi
x86_64-linux-android x86_64 x86_64-linux-android
i686-linux-android x86 i686-linux-android
ARCHITECTURES
mkdir -p dist
printf 'sdk.dir=%s\n' "$sdk" > android/local.properties
if [[ "$release" -eq 1 ]]; then
    gradle_args=(assembleRelease)
    build_type=release
else
    gradle_args=(assembleDebug)
    build_type=debug
fi
if [[ "$apk_abi" == arm64-v8a ]]; then
    gradle_args+=("-PvfontAbi=$apk_abi")
    if [[ "$release" -eq 1 ]]; then
        checksum_name=SHA256SUMS-arm64-v8a.txt
    else
        checksum_name=SHA256SUMS-debug-arm64-v8a.txt
    fi
fi
(cd android && bash gradlew "${gradle_args[@]}")
built_apk="$app_build_dir/outputs/apk/$build_type/app-$build_type.apk"
version=$(sed -n 's/^version = "\([^"]*\)"$/\1/p' Cargo.toml | head -n 1)
if [[ "$release" -eq 1 ]]; then
    apk="VFont-$version-$apk_abi.apk"
else
    apk="VFont-$version-debug-$apk_abi.apk"
fi
cp "$built_apk" "dist/$apk"
if command -v sha256sum >/dev/null; then
    (cd dist && sha256sum "$apk" > "$checksum_name")
else
    (cd dist && shasum -a 256 "$apk" > "$checksum_name")
fi
printf 'Built dist/%s\n' "$apk"
