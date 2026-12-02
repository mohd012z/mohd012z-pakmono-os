# Pakmono ROM mirror policy

Catalog links are references, not verified bootable ROMs or downloaded files.

| Source | Upstream | Role |
|---|---|---|
| AOSP | https://android.googlesource.com/platform/manifest | Canonical source |
| AOSP mirror | https://github.com/aosp-mirror | Partial read-only source mirror |
| GSI | https://developer.android.com/topic/generic-system-image/releases | System image reference |
| LineageOS | https://download.lineageos.org/ | Device-specific images |
| QEMU | https://gitlab.com/qemu-project/qemu | Runtime source candidate |

Official mirroring instructions: https://source.android.com/docs/setup/download/troubleshoot-sync

Use pinned revisions and preserve licenses. Binary mirrors must serve identical bytes verified against an independently trusted digest. Do not redistribute vendor images without rights. AOSP user and userdebug are proposed separate guest builds, not verified bootable profiles. Full source sync is not suitable for the current RM0 APK workflow. Keep large image assets out of Git. No actual source sync or ROM transfer has been performed.

Pending: signed catalog, mirror failover on transient errors, bounded resume, cache quota, complete guest boot verification. Never fall back after a digest mismatch or permission failure.
