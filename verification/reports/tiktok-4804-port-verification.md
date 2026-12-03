# TikTok 48.0.4 and HushFeed 0.86.0 verification

Checked on 2026-12-02. HushFeed 0.86.0 was the latest published release in the upstream list, including prereleases. Its release names 158 patches for global TikTok 48.0.4 and separate TikTok Lite support. This add-on targets the global APK.

| Input | Exact identity |
| --- | --- |
| Original TikTok APK | `com.zhiliaoapp.musically` 48.0.4 / 2024800040, 489,051,247 bytes, arm64-v8a and armeabi-v7a, min SDK 23, target SDK 36 |
| Original APK SHA-256 | `596d8a1841a47017e6f64eed2a091a175a96711cd7c8e261ab316f1115367c09` |
| Original signer SHA-256 | `9041803e91bcb814b4b4399fb5c85a91640b755e5e8ba76813814bf4cf2ab5ba` |
| HushFeed 0.86.0 release source | `fa968ddcc473dfa64e85f62a05b18e87dd8073d5` |
| HushFeed 0.86.0 MPP SHA-256 | `1b71a300f5ad43c74de0d64b04d5a5d2013222f907f94dbf0445e47ffeacfa24` |
| Minimum engine | Patcher 2.6.0 at `0ddca867bd9d570fc073e5a2e93c4d8eda26ec13` and Smali `5a5249e22f` |
| Local Add-ons bundle | 0.11.0-beta.1, 138,711 bytes, SHA-256 `b9e9462880b3fe4dd3edd6460ad855cbb4ec7ee7184f45ef0abf244414f07527` |

The supplied original was copied to ignored `verification/inputs/tiktok-48.0.4/original.apk`. AAPT2 36.0.0 read the manifest and ABIs. apksigner verified v1, v2, v3 and Source Stamp. The APK's full hash matches [APKMirror](https://www.apkmirror.com/apk/tiktok-pte-ltd/tik-tok-including-musical-ly/tiktok-48-0-4-release/tiktok-48-0-4-2-android-apk-download/). The [HushFeed release](https://github.com/SysAdminDoc/HushFeed/releases/tag/v0.86.0) requires Manager 2.8.0+ or Desktop 2.4.0+. The published HushFeed MPP was tested as a separate source.

## Native settings and pop-outs

Both settings pages use the released HushFeed section header and `SettingsListAdapter`. The native switches, expandable group, list-mode behavior and inline 1–20 collection slider remain accessible through BDCrusher's Settings. The compiled verifier checks the actual HushFeed menu/list bindings, the preserved native fragment arguments and the two feature pages' shared renderer.

The Favorites dialog and Sound popup call the released HushFeed `GlassSheets.track(View,String,Window,boolean)` at their normal menu entry points. HushFeed applies its Glass sheets and menus toggle, opacity and corner style. Favorites supplies its actual window so HushFeed can use Android 12 window or content blur where available. Sound retains its non-focusable popup and uses the native glass tint and rim. HushFeed’s video sampler needs a focused window. API 23 uses the rounded opaque fallback when HushFeed cannot recognize the gradient surface. With glass off the sheet colors follow the live app theme, including the AMOLED switch.

AAPT2 checked the compiled 2.6.0 all-patch resources in both source orders. `attr/a2a` (0x7f0603e8) routes through dark `ail` (0x7f060668) or light `axx` (0x7f06089e). Dark AMOLED resolves to `#FF000000`, light to `#FFFFFFFF`, and the compiled table carries HushFeed's stock restore attribute. See [palette evidence](tiktok-4804-palette-audit.json).

## Verification

- The JDK 17 build, three Android lint tasks and isolated payload audit passed. The bundle contains 61 unique add-on runtime classes. The compile-only HushFeed stubs stay out of the payloads.
- 74 JUnit/Robolectric tests and seven release-helper tests passed. The simulated Android API 28 flows exercised clicking into the opened settings pages, the inline slider, pop-out registration and Sound touch handling. The native glass and settings calls used test doubles for the Android simulations and were separately resolved against the actual released HushFeed DEX in the combination tests.
- On Patcher 2.6.0, both add-ons compiled with all 158 global HushFeed patches in both source orders. Collections and Sound each compiled with only HushFeed Settings. Four negative cases rejected a missing HushFeed Settings dependency or a duplicate add-on. The seven-role Sound audit passed on both full combinations and Sound alone.
- The Sound audit verifies the original login gate, initialized MusicCollectViewModel, native add operation, host completion callback, two disc bindings and the same 200/500 ms hold-delay branches as native Favorites. Collections verification checks the complete original renderer frame, native pagination and single stock fallback.

## Morphe prerelease and stable engines

The same add-on and HushFeed bytes pass both source orders with all 158 global patches on Patcher 2.7.0 at `d90704f03a00a20a30e1b0875255a281a684adfc` and Smali `aee934e659`. This is the engine pinned by [Morphe Manager 2.9.1-dev.3](https://github.com/MorpheApp/morphe-manager/releases/tag/v2.9.1-dev.3), source `1511e202ff00d4fd38109682156003132909397e`.

[Morphe Manager 2.10.0](https://github.com/MorpheApp/morphe-manager/releases/tag/v2.10.0), source `2fde9c723803b3797b0ffb61ce6228c5717619e2`, pins Patcher 2.8.0 at `8ab9c085135008e0647d4c7f70b6a5b7d555da53` and the same Smali. HushFeed's default **Show the progress bar** throws `Index 0 out of bounds for length 0` from the engine's external label insertion. Selecting only HushFeed Settings and Show the progress bar reproduces the same error. See the [full combination failure](port14-manager-stable-patches-0.86.0-both-all-hush-first.json) and [HushFeed-only failure](port14-manager-stable-patches-0.86.0-hush-only-progress-hush-first.json). Use the verified prerelease engine for the full patch selection.

Both add-ons pass on Patcher 2.8.0 with the other 157 HushFeed patches in both source orders. The [evidence index](tiktok-4804-port-evidence.json) records those passes, the two failure reproductions and all earlier cases for this bundle.

## Device acceptance

The local patcher checks ran the normal patch inputs and compiled DEX/resources, and Robolectric exercised the settings and gesture entry points. No patched app was signed or installed. The Android Manager UI and phone behavior still need confirmation, including glass appearance, touch timing, collection paging and persistence of favorited sounds in TikTok. Settings and workflow are in [README](../../README.md). The published beta uses the exact bundle bytes from these local tests.
