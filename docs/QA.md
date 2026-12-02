# Pakmono OS V0.3 — Test evidence and acceptance gates

## Executed in analysis environment (2026-12-02)

- `VPhoneOS_5.2.6_apks.apk` SHA-256: `323ca9ba17e9453c24829c786d144190e0cf856fd6a7459fd16c8e686a425a12`, 5,003 ZIP entries, nine DEX files, 33 ARM64 ELF libraries; no complete guest image.
- Custom DEX method-table scan: `RomDownloadService` 13 declared methods/13 with Java bytecode, `RomManager` 29 declared/13 native, `VPhoneGaGaLibHelper` 97 declared/82 native, `SettingRootActivity` 27 declared, `VirtualPhoneSurfaceView` 16 declared.
- `readelf -h` of `libVPhoneGaGaLib.so`, `libuserkernel64.so`, `libOpenglRender.so`: ELF64 AArch64 dynamic objects. `readelf -Ws` confirms exported Java JNI functions for `StartGaGaOs`/other methods; full boot behavior not established.
- `javac` 21 compiled standalone equivalent copies of the `GuestSession` and `SourcePolicy` pure-Java logic. Standalone harness passed 10 guest lifecycle assertions and 10 URL-policy assertions. This is a **limited smoke test**, not a Gradle/JUnit run from checked-out repository source.

## Not run / not proven

- Android SDK compile, `gradle :app:testDebugUnitTest :app:lintDebug :app:assembleDebug`; Android SDK and Gradle unavailable locally.
- GitHub Actions build/workflow run: workflow is committed but configured `workflow_dispatch` only and has not been run through this session.
- APK install, launch, overlay behavior, Android 16 permissions, Wi-Fi download, cancellation, SHA-256 read/write, signed APK validation.
- Full decompilation of VPhoneOS or AndVM native runtime and full Java/JNI call graph.
- ARM64 QEMU native backend compilation, Linux guest boot, Android GSI compatibility, guest root privileges, guest display, ADB bridge, snapshots.

## CI launch

GitHub Actions → **Pakmono Android build** → **Run workflow** on `main`. Verify all test/lint/build/sign/zipalign stages before trusting the downloadable APK.

## Device acceptance checklist

- Install `Pakmono_OS_V0.3_ARM64_debug.apk` on Poco F6 Pro Android 16; capture `adb logcat` or device diagnostics.
- Check Home/Images/Settings navigation, portrait/landscape, TalkBack labels, large fonts.
- Deny overlay permission, then grant; test drag, expand, tap to open app, close overlay, notification and process kill.
- Import a known small fixture from Documents with official SHA-256, test wrong SHA-256, zero-byte input, oversized input, file-picker cancellation, duplicate import, storage full.
- Wi-Fi-only download: HTTPS accepted host, redirect rejection, HTTP rejection, lookalike hostname rejection, mobile-network rejection, SHA-256 mismatch and cleanup.
- Verify rooted guest toggle never requests host root, and guest start remains blocked absent a compatible backend.
- For genuine VM milestone: verify separate Linux and Android guest boot logs, hash-pinned images, CPU/RAM/storage pressure, guest/host root isolation, thermal throttling, display/input/audio and snapshot restore.

## Release rules

No passing APK claims without actual CI artifact and signature check. No guest boot claims without device logs. No vendor ROM redistribution or private binary reuse without explicit rights and compatibility evidence.
