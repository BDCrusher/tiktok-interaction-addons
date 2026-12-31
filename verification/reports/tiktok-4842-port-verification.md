# TikTok 48.4.2 and HushFeed 0.91.0 verification

Checked December 31, 2026. HushFeed 0.91.0 was the newest published release, including prereleases. It targets original global TikTok 48.4.2. [HushFeed release](https://github.com/SysAdminDoc/HushFeed/releases/tag/v0.91.0)

| Artifact | Exact identity |
| --- | --- |
| Original APK | com.zhiliaoapp.musically 48.4.2 / 2024804020, 498,703,134 bytes, arm64-v8a and armeabi-v7a, min SDK 23, target SDK 36 |
| APK SHA-256 | `18eaa8e778651cf22175d6856762ec4fbf901cdd8fdf728368824a8b891e6c83` |
| APK signer SHA-256 | `9041803e91bcb814b4b4399fb5c85a91640b755e5e8ba76813814bf4cf2ab5ba` |
| HushFeed source | `61f5e1c6dc1378d86bf5bd3bcdfd26d8357b3404` |
| HushFeed MPP SHA-256 | `a37ab582f4c3fb42b35de6c4ba69b124ebc76219fe1ed413742c4d726d9b33ef` |
| Add-ons MPP | 0.15.0-beta.1, 136,920 bytes, SHA-256 `92f20cc874f82617d4c404f319d6afc9cac4d9aa37a87e3f1bf2dd56d8202415` |
| Patcher 2.9.2 | `f6c415db98aebf577727fbfb51b9ca3dd55e0490`, Smali `a68ae1212f`, ARSCLib `07bc67108b` |
| Patcher 2.10.0-dev.4 | `cf9d0e5799accf7a8eca13d682f54e42ca208090`, Smali `3f70846653`, ARSCLib `cee82d6692` |

AAPT2 36.0.0 confirmed the original manifest and resource table. apksigner 36.0.0 verified APK signature schemes v1, v2 and v3. The supplied APK and ignored copy matched HushFeed’s pinned fixture digest. The MPP matched both the published checksum and GitHub’s asset digest. [Pinned HushFeed fixture](https://github.com/SysAdminDoc/HushFeed/blob/61f5e1c6dc1378d86bf5bd3bcdfd26d8357b3404/README.md#L400)

## Settings and native actions

BDCrusher’s Settings is a native category under the App group. HushFeed displays it in its home cards, grid, category chips, settings list and wide two-pane view. The factory supplies the two searchable controls to HushFeed’s preference tree. The inline Off/1–20 collection slider and Sound switch use the existing add-on preferences. The native page reset uses HushFeed’s Undo banner. Compiled checks verify the actual host enum, group, page and search paths and the per-category reset hook. Robolectric exercises the add-on row factories, slider, switch and reset/undo callbacks.

Favorites uses the new renderer, paging and haptic boundaries. The full sheet’s search and Hide Create hooks and the quick Favorites dark, sorting, count and direct-open hooks survive in compiled combinations. The personal count applies when enabled. HushFeed’s count applies with the slider Off. Sound uses TikTok’s existing disc binding, window dispatch, sign-in prompt and native sound favorite action with completion feedback. HushFeed’s RailHold callback stays on the native video hold timer. Both menus share HushFeed’s glass renderer and follow live opaque sheet colors in stock mode. AAPT2 checked the `a5_` sheet token, dark `all`, light `b0y`, and the AMOLED restore slot.

## Test results and coverage

- Both source orders passed the broad combination on Patcher 2.9.2 and 2.10.0-dev.4. Each add-on also passed with HushFeed Settings alone on 2.9.2. Four negative cases rejected missing Settings or duplicate selections. The native Sound lifecycle and gesture audit passed the four broad cases and Sound alone.

- 63 JUnit/Robolectric tests, seven release-helper tests, three Android lint tasks and the payload isolation audit passed. The bundle contains 48 unique add-on runtime classes.
- Broad combinations use 157 of HushFeed’s 170 global patches, with the exact selections in the JSON evidence. They omit settings unrelated to this port that change login, certificate trust, account-challenge, identity and network behavior, and Remove chosen permissions requires explicit options. The TikTok Lite patches target a different package.
- Manager 2.13.0 is HushFeed’s minimum. Manager 2.14.0-dev.8 bundles Patcher 2.10.0-dev.4. These checks ran the Patcher engines directly. [Manager 2.13.0](https://github.com/MorpheApp/morphe-manager/releases/tag/v2.13.0) · [Manager 2.14.0-dev.8](https://github.com/MorpheApp/morphe-manager/releases/tag/v2.14.0-dev.8)
- Phone validation is pending for visual parity, foldable navigation, actual collection paging and sound favorite persistence. The local checks use compiled DEX/resources and Android API 28 simulation.

[Exact combination evidence](tiktok-4842-port-evidence.json) · [Compiled palette](tiktok-4842-palette-audit.json) · [Build and install](../../README.md)
