# TikTok 48.1.3 and HushFeed 0.87.0 verification

Verified on 2026-12-10. HushFeed 0.87.0 was the latest published release, including prereleases, and targets global TikTok 48.1.3. Its separate TikTok Lite patches are outside the add-on compatibility target. [HushFeed release](https://github.com/SysAdminDoc/HushFeed/releases/tag/v0.87.0)

| Input | Exact identity |
| --- | --- |
| Original APK | com.zhiliaoapp.musically 48.1.3 / 2024801030, 491,783,073 bytes, arm64-v8a and armeabi-v7a, min SDK 23, target SDK 36 |
| APK SHA-256 | 4836d67b9e7debea0fe4e760fbbb17e49059311eec3578ad05cb1984dd064a10 |
| APK signer SHA-256 | 9041803e91bcb814b4b4399fb5c85a91640b755e5e8ba76813814bf4cf2ab5ba |
| HushFeed source | 65400ac84d477f995addbd15892d0446cd26fb18 |
| HushFeed MPP SHA-256 | 9550280174a7c921bcf324f3cc9d62ca339f28db8f1eecbd23e8e1903caf6489 |
| Add-ons bundle | 0.12.0-beta.1, 134580 bytes, SHA-256 b08482fab0e216c5287def768b06fbc8f33b1986df0a338e7b531fcfc0af66b5 |
| Build engine | Patcher 2.8.2 at b3ec1e5994373d952c22a72942fab29b100cf672, Smali a68ae1212f |

AAPT2 read the manifest, ABIs and resource table. apksigner verified the original. The supplied APK and the ignored local input matched byte-for-byte. GitHub's asset digest and the publisher's checksum matched the downloaded HushFeed MPP.

Both feature pages reuse HushFeed’s released header and list adapter inside its settings activity. The hub uses HushFeed’s compact menu component and tile styling. Collection popup is a single inline slider with brief help. Off uses the stored enable preference, and choosing 1–20 enables the popup and saves the count. Sound shows one switch. Both menus keep the released glass integration.

The port resolves the native Favorites response, row cap, More threshold, clipped hit test, row highlight and paging contracts against the original DEX. The Sound bridge uses the current disc owner, native hold delays, in-app sign-in and the host sound-save coroutine. Full patched resources in both source orders map the opaque a2c sheet token through dark ain or light axz. The table contains black AMOLED, white light and the stock restore attribute.

## Verification

- 74 JUnit and Robolectric tests, seven release-helper tests, three Android lint tasks and the isolated payload audit passed. The bundle contains 51 unique add-on classes. The tests use Android API 28 simulations.
- Patcher 2.8.2 compiled both add-ons with all 161 global HushFeed patches, including Show the progress bar, in both source orders. Each add-on compiled individually with HushFeed Settings. Missing Settings and duplicate selection were rejected for each. The seven-role Sound audit passed for both full selections and Sound alone.
- Patcher 2.9.0-dev.9, pinned by Morphe Manager 2.11.0-dev.13, compiled the same exact add-ons and HushFeed bundles with all 161 global patches in both source orders. The seven-role Sound audit passed on both. [Manager prerelease](https://github.com/MorpheApp/morphe-manager/releases/tag/v2.11.0-dev.13)
- No APK was signed or installed. Phone rendering, hold timing, collection paging, and sound favorite persistence remain to be checked.

[Exact combination evidence](tiktok-4813-port-evidence.json) · [Build and install](../../README.md)
