# TikTok 48.2.1 and HushFeed 0.88.0 verification

Checked 2026-12-13. HushFeed 0.88.0 was the newest published HushFeed release, including prereleases. It targets global TikTok 48.2.1 and has separate TikTok Lite coverage. [HushFeed release](https://github.com/SysAdminDoc/HushFeed/releases/tag/v0.88.0)

| Artifact | Exact identity |
| --- | --- |
| Original APK | com.zhiliaoapp.musically 48.2.1 / 2024802010, 494,460,908 bytes, arm64-v8a and armeabi-v7a, min SDK 23, target SDK 36 |
| APK SHA-256 | `63b2eb96101f04ac7b1900b2008efaff2b82f7ce474488ef8cd1c903f4efdc3c` |
| APK signer SHA-256 | `9041803e91bcb814b4b4399fb5c85a91640b755e5e8ba76813814bf4cf2ab5ba` |
| HushFeed source | `a756b5586d4c3ebd3cec038fd1f93df8c9f83743` |
| HushFeed MPP SHA-256 | `266c24836890a11f499109b1865cd491c90a4a245152d1a484dfea68e7f9ec90` |
| Add-ons bundle | 0.13.0-beta.1, 134611 bytes, SHA-256 `f77ae9688eb4898f3bcedfd16f69f28622e645e5497d16179ac63b140faaeb28` |
| Patcher | 2.9.0 at `b9720eab53db7363d446299af4f37131d8c556fa`, Smali `a68ae1212f`, ARSCLib `e016e76dcc` |

AAPT2 36.0.0 read the manifest and resource table. apksigner 36.0.0 verified v1, v2, v3 and Source Stamp. The supplied original and the copy in ignored verification inputs matched. The downloaded HushFeed MPP matched both the publisher’s checksum and GitHub’s asset digest. The original archive exceeds Toolkit’s cumulative ZIP entry limit, so native bindings and output were checked directly with dexlib2.

## Settings, Favorites and Sound

Both opened add-on pages use the published HushFeed 0.88.0 header and native settings renderer. Collection popup keeps the inline Off/1–20 slider and short help. Sound button actions keeps one switch. The hold menus use the released glass renderer. The opaque theme fallback uses sheet token `a2o` (0x7f0603eb), which maps through dark `aj0` (0x7f06066c) or light `ayc` (0x7f0608a3). AAPT2 verified black AMOLED, white light and the stock restore attribute in both compiled source orders.

Favorites uses the new native response, paging, choice and haptic bindings. The compiled audit verifies both HushFeed’s quick Favorites dark paint and its new search hook on the full Add to collection sheet. Sound uses the verified native disc lifecycle, 200/500 ms Favorites hold timing, in-app sign-in and native sound favorite action with completion feedback.

## Compatibility checks

- Both source orders compiled against all 162 global HushFeed patches on Patcher 2.9.0. Each add-on compiled separately with HushFeed Settings. Four negative cases rejected missing Settings or duplicate add-on selection. The seven-role Sound hook audit passed for both full combinations and for Sound alone.
- 74 JUnit/Robolectric tests, seven release-helper tests, three Android lint tasks and the payload isolation audit passed. The bundle has 51 unique add-on runtime classes. The simulated settings and gesture tests use Android API 28.
- Manager **2.11.0** is the upstream floor. The latest tested-engine prerelease, **Manager 2.12.0-dev.1**, also pins Patcher 2.9.0. The tests ran that engine directly. [Manager 2.11.0](https://github.com/MorpheApp/morphe-manager/releases/tag/v2.11.0) · [Manager 2.12.0-dev.1](https://github.com/MorpheApp/morphe-manager/releases/tag/v2.12.0-dev.1)
- Phone rendering, real gestures, collection search and paging, and sound favorite persistence still need device confirmation. These checks did not sign or install a patched TikTok APK.

[Exact combination evidence](tiktok-4821-port-evidence.json) · [Compiled palette](tiktok-4821-palette-audit.json) · [Build and install](../../README.md)
