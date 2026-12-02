# Pakmono OS — Android virtual-machine research host

[Architecture and reverse-engineering evidence](docs/ARCHITECTURE.md) · [Official AndVM reference](https://andvm.cn/en/) · [UI concept](https://canva.link/fwnrliqlacpa2fr)

## Status: V0.3 host implementation (not a bootable Android VM)

Pakmono OS is an **independent Android application**, `com.pakmono.os`. It currently provides a compact dashboard, host hardware hints, configuration for standard and rooted lab guest modes, checksum-verified ROM asset imports/downloads, and a user-initiated draggable floating controller. **No native Android guest runtime has been integrated or boot-tested.** Rooted guest selection never requests root on the host phone.

### Current code map

```
app/src/main/java/com/pakmono/os/
  MainActivity.java                  native compact Home / Images / Settings UI
  core/GuestSession.java            synchronized guest state machine
  core/RuntimeBackend.java          runtime start/stop contract
  core/UnavailableBackend.java      fail-closed backend (no fake VM)
  core/HostCapabilities.java        host ARM64, AVF, /dev/kvm diagnostic hints
  core/OsSourceRegistry.java        official reference links; vendor research lead only
  core/SourcePolicy.java            official HTTPS host allowlist
  store/ImageStore.java             app-private, SHA-256-verified bounded import
  store/ImageDownloader.java        user-initiated Wi-Fi-only verified HTTPS download
  overlay/FloatingService.java      user-initiated draggable host floating control
app/src/test/java/com/pakmono/os/core/
  GuestSessionTest.java             lifecycle and failure checks
  SourcePolicyTest.java             reject HTTP, lookalikes and private vendors
.github/workflows/android.yml       manual test, lint, APK build, verify, artifacts
```

### Security posture

- No VIP authorization bypass, proprietary binary extraction, private authenticated vendor downloads, host flash operations or host-root escalation.
- ROM downloads require an HTTPS direct URL on the explicit official-source allowlist, supplied independently verified release SHA-256, and Wi-Fi. No redirects are followed.
- User may import a local file via Android's document picker, still subject to SHA-256 verification and a 6 GiB maximum. Imported content is stored as an unclassified `.asset`, **not** assumed to be bootable.
- Guest boot is disabled until a real backend is implemented and validated. AVF advertised by the host is not access to restricted AVF APIs.
- Overlay is optional and explicitly permission-gated; it opens the host application and reports no guest running.

## Produce the debug APK

In GitHub: **Actions → Pakmono Android build → Run workflow → main**.
If the workflow passes, download `Pakmono-OS-V0.3-ARM64-debug`; it contains `Pakmono_OS_V0.3_ARM64_debug.apk` and `SHA256SUMS`. GitHub's job must actually pass before claiming a valid artifact. No Android SDK or Gradle compiler is available in this chat's local environment.

## Roadmap to genuine virtualization

1. Evaluate an independent QEMU-based ARM64 backend, including licensing and a reproducible native build. QubeVM is a GPLv3 research candidate, **not integrated**.
2. Boot a known-compatible Linux ARM64 guest and validate CPU, storage, serial console and lifecycle.
3. Build a complete compatible Android ARM64 guest boot chain; a GSI `system.img` alone is not a VM.
4. Add guest display, audio, touch/keyboard, ADB bridge, snapshot handling, device mapping and consistent state recovery.
5. Verify on a real Poco F6 Pro, then gate any rooted guest debug support separately from optional host acceleration.

See [architecture evidence](docs/ARCHITECTURE.md) for class/method inventory and the host/guest privilege matrix.
