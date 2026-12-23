# TikTok 48.3.3 and HushFeed 0.89.0 verification

Checked 2026-12-23. HushFeed 0.89.0 was the newest published HushFeed release, including prereleases. It targets global TikTok 48.3.3 and has separate TikTok Lite coverage. [HushFeed release](https://github.com/SysAdminDoc/HushFeed/releases/tag/v0.89.0)

| Artifact | Exact identity |
| --- | --- |
| Original APK | com.zhiliaoapp.musically 48.3.3 / 2024803030, 485,042,032 bytes, arm64-v8a and armeabi-v7a, min SDK 23, target SDK 36 |
| APK SHA-256 | `1440dacb5f574e5fa2a4d0010914e056543e2667395cad8978a662e0db8cf890` |
| APK signer SHA-256 | `9041803e91bcb814b4b4399fb5c85a91640b755e5e8ba76813814bf4cf2ab5ba` |
| HushFeed source | `b07216975f2ae5da5e9384a7b654bcea91dad770` |
| HushFeed MPP SHA-256 | `d94ddf25a37bfe2494366f84f2c4390f9bc7b4425e57816bb46883925e187c57` |
| Add-ons bundle | 0.14.0-beta.1, 136948 bytes, SHA-256 `1bbd74397d208d9e3b524f8fb1f215909ccbb3393f23b0c82fc43645c2ead93b` |
| Patcher | 2.9.1 at `745b7364f1f848a7dbfb97e6d4079f2115ca7c59`, Smali `a68ae1212f`, ARSCLib `07bc67108b` |

AAPT2 36.0.0 read the manifest and resource table. apksigner 36.0.0 verified v1, v2, v3 and Source Stamp. The supplied APK matches both the ignored local copy and the hash in HushFeed’s pinned fixture. [Fixture](https://github.com/SysAdminDoc/HushFeed/blob/b07216975f2ae5da5e9384a7b654bcea91dad770/README.md#L395) The downloaded HushFeed MPP matched both the publisher’s checksum and GitHub’s asset digest. Native bindings and compiled output were checked with dexlib2.

## Settings, Favorites and Sound

Both opened add-on pages use the HushFeed 0.89.0 header and native settings renderer. The add-on’s list-mode callback now runs from SettingsHomePage.showAsList, which also handles HushFeed’s search transitions. Collection popup keeps the inline Off/1–20 slider and short help. Sound button actions keeps one switch. The hold menus use the released glass renderer. The opaque theme fallback uses sheet token `a2p` (0x7f0603eb), which maps through dark `aj1` (0x7f06066c) or light `ayd` (0x7f0608a3). AAPT2 verified black AMOLED, white light and the stock restore attribute in both compiled source orders.

Favorites uses the new native response, paging, choice and haptic bindings. The compiled audit covers HushFeed’s quick Favorites sort, count, direct-open and dark paint hooks, and the search and hide-create hooks on the full Add to collection sheet. The personal slider takes precedence when enabled. HushFeed’s count applies when the slider is Off. Sound uses the verified native disc lifecycle, 200/500 ms Favorites hold timing, in-app sign-in and native sound favorite action with completion feedback.

## Compatibility checks

- Both source orders compiled against all 165 global HushFeed patches on Patcher 2.9.1. Each add-on compiled separately with HushFeed Settings. Four negative cases rejected missing Settings or duplicate add-on selection. The seven-role Sound hook audit passed for both full combinations and for Sound alone.
- 76 JUnit/Robolectric tests, seven release-helper tests, three Android lint tasks and the payload isolation audit passed. The bundle has 52 unique add-on runtime classes. The simulated settings and gesture tests use Android API 28.
- Manager **2.12.0** is the upstream floor. The latest tested-engine prerelease, **Manager 2.12.0-dev.7**, also pins Patcher 2.9.1. The tests ran that engine directly. [Manager 2.12.0](https://github.com/MorpheApp/morphe-manager/releases/tag/v2.12.0) · [Manager 2.12.0-dev.7](https://github.com/MorpheApp/morphe-manager/releases/tag/v2.12.0-dev.7)
- Phone rendering, real gestures, collection search and paging, and sound favorite persistence still need device confirmation. These checks did not sign or install a patched TikTok APK.

[Exact combination evidence](tiktok-4833-port-evidence.json) · [Compiled palette](tiktok-4833-palette-audit.json) · [Build and install](../../README.md)
