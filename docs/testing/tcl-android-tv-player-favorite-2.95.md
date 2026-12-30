# PowerTV 2.95 — player favorite-button cleanup

**Date:** 2026-12-30  
**Build:** PowerTV Kotlin 2.95 (build 45, versionCode 295)  
**Device:** TCL Smart TV Pro (`G15_4K_GB`, Android 14 / API 34), wireless ADB

## Change

- Removed the duplicate favorite star from the top-right of the player controls
  overlay. The bottom quick toolbar keeps its **Favorite** button; the channel
  ⋮ menu still offers **Add/Remove favourite**.

## Verification

- Host suite: 58 JVM/Robolectric tests passed. `MainActivitySmokeTest` now
  expects exactly one `Add to favorites` node in the player toolbar.
- TCL Android TV: installed the 2.95 release APK over 2.94 with app data
  preserved (`versionName 2.95`, `versionCode 295`). Opened the player and
  showed the app toolbar; the UI hierarchy contained exactly one favorite node
  ("Remove from favorites") at the bottom toolbar, with no top-right favorite
  node. Select channel, Mute, Capture TV screen and Record TV screen remained.
