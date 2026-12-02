# Pakmono OS architecture and source research (2026-12-02)

**Scope:** Independent Android host application. We did not copy VPhoneOS binaries, bypass VIP features, use private ROM credentials or redistribute third-party ROMs. An APK host and a bootable Android guest are different deliverables.

## 1. Evidence sources

- VPhoneOS input: `VPhoneOS_5.2.6_apks.apk` SHA-256 `323ca9ba17e9453c24829c786d144190e0cf856fd6a7459fd16c8e686a425a12`. 5,003 archive entries, 9 DEX, 33 ARM64 native .so entries; no complete .img ROM payload in the archive.
- DEX *method table* scan, not merely string search:
  - `classes4.dex` `RomDownloadService` (13 declared methods: downloadRom, downloadRomChecked, cancelDownloadRom, checkRomUpdates, getRomAssetPath);
  - `classes4.dex` `RomDownloadHelper` (7 methods: downloadRom, cancelDownloadRom, getRomAssetPath);
  - `classes4.dex` `RomManager` (29 methods: backupRom, cloneRom, extractRom, nativeCleanupFileSystem);
  - `classes4.dex` `VPhoneGaGaLibHelper` (97 methods, many native declarations including StartGaGaOs, StopGaGaOs, SetOsRenderSurface, updateRootSwitch);
  - `classes4.dex` `IVPhoneInstance` (69 declared binder interface methods, including showSmallWindow, showSlideWindow, importApk, updateRootSwitch, start, stop);
  - `classes5.dex` `SettingRootActivity` (27 methods);
  - `classes3.dex` `VirtualPhoneSurfaceView` (16 methods, including surfaceCreated, surfaceChanged, surfaceDestroyed).
- Actual ELF headers: `libVPhoneGaGaLib.so`, `libuserkernel64.so`, `libOpenglRender.so` are ELF64 AArch64 shared libraries. Main library requires liboboe, EGL, GLESv2, OpenSLES, android, jnigraphics etc. This does not prove independent execution without their full dependency graph.
- Embedded VPhoneOS string `https://user.vphoneos.com/get_android.php?rom=%d_%s` is a research lead, **not** a verified unauthenticated ROM API or an authorized distribution source.
- AndVM (https://andvm.cn/en/): product site advertises ARM64/Android10+ host, GSI Android10-17 guests, root, ADB, floating windows, snapshots and device mapping. Public AndVM-Dev/AndVM GitHub currently only has an 8-byte README; public backend source is not established.
- QubeVM (https://github.com/rhn-1k/QubeVM): public QEMU Android host, explicitly GPL-3.0. README.developers specifies QEMU 11.1.3, NDK r30, Meson/Ninja, cross-compilation for arm64-v8a and separate native guest targets. **Candidate reference, not integrated.** Any derived integration requires GPLv3 and third-party dependency license compliance, pinned revisions and native/device tests.
- Google official AVF interfaces use privileged @SystemApi and MANAGE_VIRTUAL_MACHINE and are not generic third-party application APIs. A GSI system.img alone does not guarantee a bootable guest.

## 2. Boundaries / architecture

```
Android Host com.pakmono.os
  UI: MainActivity (Home, Images, Settings) + FloatingService
  core: GuestSession state machine + HostCapabilities + OsSourceRegistry
  store: ImageStore via ACTION_OPEN_DOCUMENT and SHA-256 private storage
  runtime: RuntimeBackend interface -> UnavailableBackend (honest failure)
  [NOT IMPLEMENTED]
  vetted QEMU/TCG native .so + optional KVM eligibility
  guest boot chain (compatible kernel+initramfs+disk+DTB+virtio)
  display/audio/input bridge + ADB bridge
  snapshot store and migration/recovery
  guest root option (debug guest only; never host su)
```

### Host / guest privilege matrix

| Host | Guest | Meaning | Current state |
| --- | --- | --- | --- |
| Unrooted | Unrooted | User-space VM, stock guest | Configuration only |
| Unrooted | Rooted | Guest-debug image with privileged guest services; host remains unrooted | Configuration only |
| Rooted | Unrooted | Optional accelerated host backend, if explicitly granted and feasible | Not implemented |
| Rooted | Rooted | Separate host KVM access and guest-debug image; guest root does not imply host root | Not implemented |

A visible /dev/kvm, AVF feature flag, or ARM64 host is not sufficient proof of available acceleration. Root must not be required by the app without explicit opt-in.

## 3. Implemented

- GuestSession provides synchronized legal state transitions, rejects start before ready, and prevents changing mode while running.
- ImageStore uses the Android file picker, a user-supplied trusted SHA-256, a 6 GiB upper bound, cancellable bounded copying, fsync and fail-closed cleanup in app-private storage. This is byte-integrity verification only; provenance must be verified independently.
- FloatingService is user-requested, requests special overlay access, displays a draggable/expandable control and runs a notification-backed service. It controls the host app, NOT a VM display.
- Android Gradle configuration and manually dispatched GitHub Actions: JVM tests, lint, assembleDebug, apksigner, zipalign and SHA256 artifact.

## 4. Outstanding runtime implementation gates

1. Verify Android CI build and debug-APK install on Poco F6 Pro Android 16.
2. Choose independently licensed QEMU backend; inspect third-party license obligations; pin SHA versions. Do **not** import VPhoneOS private native libs.
3. Cross-compile QEMU aarch64-softmmu for ARM64 Android with appropriately licensed dependencies; verify ELF and dynamic loaders.
4. Boot a permitted, known-compatible Linux ARM64 guest first and capture serial logs and QMP events. Then design and validate **complete** Android guest boot components; no GSI-only shortcut.
5. User-space rootless operation first; optional KVM after host/device permission and security testing. No AVF privilege bypass.
6. Verified ROM download manifest: authorized URL, provenance/license, published checksum/signature, optional resumable TLS download, bounded sizes, quotas, rollback on interruption.
7. Implement display/input/audio/clipboard bridging; scoped ADB; dedicated VM overlay surface; snapshot consistency and crash isolation.
8. Add device tests: boot-to-home, 1-hour stress, storage exhaustion, overlay kill/restart, rotation, host suspend/resume, thermal/CPU, root isolation, device mappings, app-install and snapshot rollback.

## 5. Status

Source evidence and class declarations verified; **complete Java/native call graph not decoded** (JADX and full disassembly unavailable). No third-party engine, bootable guest, authorized ROM server integration, host-root access or full Android guest boot was implemented. CI workflow is committed, not executed in this analysis.
