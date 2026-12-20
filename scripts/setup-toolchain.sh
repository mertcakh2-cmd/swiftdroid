#!/usr/bin/env bash
# Optional: only needed if you set autoProvision=false (the plugin installs Swift itself by default).
# Installs the official Swift toolchain + Swift SDK for Android + checks the NDK.
# Values come from https://www.swift.org/install/ (copy fresh ones when a new release ships).
set -euo pipefail
: "${SWIFT_VERSION:=6.4.3}"
: "${SWIFT_ANDROID_SDK_URL:=https://download.swift.org/swift-6.4.3-release/android-sdk/swift-6.4.3-RELEASE/swift-6.4.3-RELEASE_android.artifactbundle.tar.gz}"
: "${SWIFT_ANDROID_SDK_CHECKSUM:=a78839edf4ec161e03b9f1e22a0ef94e565ece3f3ce5c03e3c79246c6b71f0a9}"
command -v swiftly >/dev/null || { echo "Install swiftly first: https://www.swift.org/install/"; exit 1; }
swiftly install "$SWIFT_VERSION" && swiftly use "$SWIFT_VERSION"
swift sdk install "$SWIFT_ANDROID_SDK_URL" --checksum "$SWIFT_ANDROID_SDK_CHECKSUM" || true
swift sdk list
: "${ANDROID_NDK_HOME:?Set ANDROID_NDK_HOME to your NDK (see swift.org Android guide for the version)}"
SDK_DIR=$(ls -d ~/.swiftpm/swift-sdks/*android*.artifactbundle 2>/dev/null | head -1 || true)
[ -n "$SDK_DIR" ] && "$SDK_DIR/swift-android/scripts/setup-android-sdk.sh"
echo "Ready. Try: ./gradlew :sample:compileSwift"
