# PowerTV 2.94 — Sync Channels and catalogue update check

**Date:** 2026-12-30  
**Build:** PowerTV Kotlin 2.94 (build 44, versionCode 294)  
**Device:** TCL Smart TV Pro (`G15_4K_GB`, Android 14 / API 34), wireless ADB  
**Remote catalogue:** `https://powerplayx.com/PowerTV/powertv-channels.sqlite`

## Catalogue update

- Downloaded the server catalogue (18,038,784 bytes, SHA-256
  `cd7107be7294a3ef0c7888bb30c8f77003a54c575d5c2206c371ef473cb67118`).
- The updated catalogue has the same 44,614 channels / 20 categories / 233
  countries as the previous seed, with two changed channel rows:
  - channel `568`: updated Rumble stream URL
  - channel `famelack-qAUjz7SsHCH8vp`: logo changed to `channels/568.png`
- Replaced the bundled asset, the root working copy and the PowerTV website
  copy with the same SHA-256. Relative logos increased from 652 to 653; empty
  logos decreased from 36,357 to 36,356.

## Automated checks

- `:app:testDebugUnitTest` passed **58 tests**. `ChannelRepositoryTest` adds
  a sync test that modifies a downloaded copy, verifies that server rows are
  replaced, that favourites and a locally added `local-*` channel are restored,
  and that an invalid SQLite file is rejected without damaging the working DB.
- `MainActivitySmokeTest` and `MainActivityPhoneLandscapeTest` verify the
  **Sync Channels** button; the TV smoke test opens its confirmation dialog.
- `python tools/verify_catalogue.py` passed: 44,614 / 20 / 233 counts, 653
  relative logos, 120 keyset adjacency checks, and CRUD simulation.

## TV device check

- Installed 2.94 debug over the existing app (data preserved) and launched the
  guide; the header showed `v2.94` and **Sync Channels**.
- Tapped **Sync Channels**, confirmed the dialog, and saw
  `Channels synced: 44614 channels · 114 favorite(s) kept`.
- Pulled the runtime `powertv.db` via `run-as` and verified:
  - 44,614 channels and 114 favourites;
  - channel `568` has the updated Rumble URL;
  - channel `famelack-qAUjz7SsHCH8vp` has logo `channels/568.png`.
- Installed the 2.94 release APK over the debug build; the guide again showed
  `v2.94` and **Sync Channels** and retained the 114-favourite filtered guide.
