# TCL Android TV device test — PowerTV 2.89

Date: **2026-12-29** (Asia/Bangkok)

| Item | Value |
|---|---|
| Device | TCL Android TV, reported model `Smart TV Pro`, device `G15` |
| Android | 14 / API 34 (`G15-user 14 UTT2.250416.001 AU12 release-keys`) |
| Display | 3840×2160 physical, 1920×1080 override; 320 dpi; TV/no-sdcard |
| Connection | Wireless ADB after pairing with the TV's one-time on-screen code |
| Before | PowerTV 2.71 (versionCode 271), microphone permission denied |
| Final installed APK | `dist/PowerTV-kotlin-2.89.apk` (versionName 2.89, versionCode 289, build 39) |
| Final on-device SHA-256 | `2e9d3b750683e0c7599ace13ccc445f5fc1a43e821b799016f95e3faf56830d1` |
| Host suite | **47 tests** (43 pure JVM), lint **0 errors, 19 warnings** |

The TV was paired at `192.168.1.130:35807` with its on-screen pairing code,
then connected at `192.168.1.130:37505`; `adb install -r
PowerTV-kotlin-2.89.apk` returned **Success** over 2.71
with app data preserved. The installed `base.apk` SHA-256 matched the final
packaged APK above.

## 2.89 unified player toolbar result

The direct player (**CH7on**) and a working YouTube live channel (**ABC 13
Houston**) showed the same five bottom icons:

- accent **Select channel**;
- **Favorite** (Add to favorites / Remove from favorites);
- **Mute audio** / **Unmute audio**;
- **Capture TV screen**;
- **Record TV screen**.

The old top-left and left-middle back arrows were absent (**0** back-arrow
nodes). The direct player's OK-on-video action returned to the guide. The
YouTube stream played real video and audio, unlike the first catalog stream
tried (NASA: ISS HD), whose embedded YouTube live recording was unavailable.

## 2.89 Android TV remote toolbar result

The YouTube WebView normally keeps TV D-pad focus inside the embedded player.
PowerTV now intercepts the remote's MENU/INFO key at the Activity while a
YouTube player is open, shows its own toolbar, and starts a visible selection
ring on **Select channel**. D-pad Left/Right moves the ring across the five
app icons, OK activates the selected icon, and BACK closes the remote mode.
YouTube's own controls still receive the D-pad outside this app-toolbar mode.

Verified on the final installed APK:

1. After the toolbar auto-hid, MENU/INFO restored it with the ring on **Select
   channel**.
2. D-pad Right moved the ring to **Favorite**.
3. OK changed both favorite stars to **Remove from favorites** and displayed
   **Added to favorites**; a second OK restored **Add to favorites** and
   displayed **Removed from favorites**.
4. Right moved the ring to **Mute**; OK showed **Unmute audio** and the muted
   volume icon; a second OK restored **Mute audio**.
5. Left twice returned the ring to **Select channel**. OK returned to the
   guide with search `abc` and the YouTube filter still applied.

The TCL test verified the Mute/Unmute toolbar state and saved preference. The
audio-level proof (audible → digital silence → audible in a screen recording)
comes from the HONOR Magic 7 Pro; no audio-level recording was made on the TV.

## Data and cleanup

The guide was restored to its original view: search **`7on`**, **All channels**
filter and **3 channels** (`107one`, `237ONAIR`, `CH7on`). The ABC 13 favorite
state and the mute preference were restored. No channel was added, edited or
deleted, no recordings were made on the TV, and app data was not cleared. The
mic permission remained denied as found.

## Evidence

- [Remote ring on Select channel](tcl-android-tv/unified-toolbar-remote-select-2.89.png)
- [Remote ring on Favorite](tcl-android-tv/unified-toolbar-remote-favorite-2.89.png)
- [Favorite added](tcl-android-tv/unified-toolbar-remote-favorite-added-2.89.png)
- [Mute selected / Unmute audio shown](tcl-android-tv/unified-toolbar-remote-mute-2.89.png)
- [Restored “7on” guide](tcl-android-tv/guide-restored-2.89.png)

The final 2.89 package was verified on this TCL Android TV and later on the
HONOR X7. The HONOR Magic 7 Pro was tested on the earlier 2.89 build
(`a187dd6b868c456c6b27a17c200e67e471b95890cea453ef195c854f9854ebea`) with the
same unified toolbar, favorite and mute behavior, before this Android TV
remote-toolbar addition; it was offline before the final APK could be
reinstalled.
