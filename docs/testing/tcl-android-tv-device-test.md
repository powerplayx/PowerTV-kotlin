# TCL Android TV device test — PowerTV 2.89 / 2.91 / 2.92 / 2.93

Date: **2026-12-29** (2.89); **2026-12-30** (2.91–2.93 retests) (Asia/Bangkok)

| Item | Value |
|---|---|
| Device | TCL Android TV, reported model `Smart TV Pro`, device `G15` |
| Android | 14 / API 34 (`G15-user 14 UTT2.250416.001 AU12 release-keys`) |
| Display | 3840×2160 physical, 1920×1080 override; 320 dpi; TV/no-sdcard |
| Connection | Wireless ADB after pairing with the TV's one-time on-screen code |
| Before | PowerTV 2.71 (versionCode 271) for the 2.89 test; PowerTV 2.90 before the 2.91 retest; PowerTV 2.92 before the 2.93 in-app update; microphone permission denied |
| Earlier 2.89 APK | `dist/PowerTV-kotlin-2.89.apk` (versionName 2.89, versionCode 289, build 39) |
| Earlier 2.89 on-device SHA-256 | `2e9d3b750683e0c7599ace13ccc445f5fc1a43e821b799016f95e3faf56830d1` |
| Earlier 2.91 APK | `dist/PowerTV-kotlin-2.91.apk` (versionName 2.91, versionCode 291, build 41) |
| Earlier 2.91 on-device SHA-256 | `341bd66c7febfaab0e4d0186c969e2e87df184cadc4e7318ba6b5478355a20cd` |
| Earlier 2.92 APK | `dist/PowerTV-kotlin-2.92.apk` (versionName 2.92, versionCode 292, build 42) |
| Earlier 2.92 on-device SHA-256 | `deaaa0c9525a60759f92aba6ad72bb1cdb70345c2b291b6a0f58d5dac123bb01` |
| Final installed APK | `dist/PowerTV-kotlin-2.93.apk` (versionName 2.93, versionCode 293, build 43) |
| Final on-device SHA-256 | `cfcbb0f4ad7d0c572eecb47bb823733a7016adf8cc88036818f8b7d7af44b48d` |
| Host suite | **57 tests** (46 pure JVM), lint **0 errors, 25 warnings** (2.92 and 2.93); earlier 2.91: 47 tests, 25 warnings; 2.89: 19 warnings |

The TV was paired at `192.168.1.130:35807` with its on-screen pairing code,
then connected at `192.168.1.130:37505`; `adb install -r
PowerTV-kotlin-2.89.apk` returned **Success** over 2.71
with app data preserved. The installed `base.apk` SHA-256 matched the final
packaged APK above.

The TV was on PowerTV 2.90 when the 2.91 retest began. `adb install -r
PowerTV-kotlin-2.91.apk` returned **Success** over 2.90 with app data preserved,
and the installed `base.apk` SHA-256 matched the final 2.91 package above.

## 2.93 in-app update and guide version label result

The TCL was on the official 2.92 release, with **Install unknown apps** already
Allowed for PowerTV. Once GitHub's latest-release endpoint reported v2.93, a
cold start of 2.92 showed **Update available** over the saved **All the K-POP**
YouTube player:

- `PowerTV 2.93 is available from GitHub. You have 2.92. Download size: 18.8 MB.`
- The dialog showed the new 2.93 release notes. **Update now** had focus; OK
  started the download. The downloaded APK passed its SHA-256 check.
- Because the install permission was already allowed, the app opened the
  Android package installer directly, without the Settings detour.
- The installer showed **Do you want to update this app?**; the prompt was
  confirmed and the next screen read **App installed.**
- The TCL then reported versionName **2.93**, versionCode **293**, and
  installed `base.apk` SHA-256
  `cfcbb0f4ad7d0c572eecb47bb823733a7016adf8cc88036818f8b7d7af44b48d` — the
  official 2.93 release hash.
- Opening the app resumed the saved **All the K-POP** YouTube player. Back
  returned to the guide, which showed `v2.93` beside `LIVE TELEVISION GUIDE`,
  the YouTube filter selected, blank search and **4,329 channels**.

The test did not edit channels, favorites, searches, filters or recordings.
The PowerTV install permission remained Allowed. The host suite passed **57
tests** (46 pure JVM) with lint **0 errors, 25 warnings**.

- [Update available for 2.93](tcl-android-tv/update-available-2.93.png)
- [Android package installer prompt](tcl-android-tv/update-installer-prompt-2.93.png)
- [App installed screen](tcl-android-tv/update-installed-2.93.png)
- [Guide with v2.93 and 4,329 YouTube-filtered channels](tcl-android-tv/guide-version-2.93.png)

## 2.92 GitHub in-app update result

The TV first received a locally built, **unpublished updater-enabled 2.91 test
build** over the published 2.91 APK. It had the same package identity, debug
signature, versionName 2.91 and versionCode 291, so installation preserved app
data. It was built from the 2.92 source with `-PbuildNumber=41` and is not in
`dist` or any GitHub release. The published 2.91 APK predates the updater.

After GitHub v2.92 was published, the TCL was cold-started. The app resumed
the saved **All the K-POP** YouTube player. The startup check reached
`https://api.github.com/repos/powerplayx/PowerTV-kotlin/releases/latest`
(HTTP 200), parsed v2.92 with its checksum, and showed a remote-focused
**Update available** dialog over the player:

- `PowerTV 2.92 is available from GitHub. You have 2.91. Download size: 18.8 MB.`
- D-pad Left moved focus from **Update now** to **Later**, and Right returned
  it to **Update now**. The underlying YouTube player did not receive those
  keys.
- OK on **Update now** downloaded the APK and, after SHA-256 verification,
  opened Android TV's **Install unknown apps** settings for PowerTV.
- In Settings, PowerTV changed from **Not allowed** to **Allowed**. After
  returning to PowerTV, Android's package installer showed **Do you want to
  update this app?** and completed the update.
- TCL then reported versionName **2.92**, versionCode **292**, and installed
  `base.apk` SHA-256
  `deaaa0c9525a60759f92aba6ad72bb1cdb70345c2b291b6a0f58d5dac123bb01` — the
  official release hash.
- After the update, the guide had blank search, All countries, the YouTube
  filter selected and **4,329 channels**, with the order TV, Radio, YouTube,
  Favorite. App data was preserved. A further cold start of official 2.92
  showed no update prompt and returned to the same guide.

The test left PowerTV's **Install unknown apps** permission Allowed so future
updates can reach the package installer. No channels, favorites, search,
filters or recordings were edited. The host suite passed **57 tests** (46 pure
JVM) with lint **0 errors, 25 warnings**.

- [Update available over the YouTube player](tcl-android-tv/update-available-2.92.png)
- [PowerTV allowed in Install unknown apps](tcl-android-tv/update-unknown-sources-2.92.png)
- [Android package installer prompt](tcl-android-tv/update-installer-prompt-2.92.png)
- [Guide after the update](tcl-android-tv/guide-after-update-2.92.png)

## 2.91 YouTube D-pad and guide icon order result

On launch the app returned to the saved **All the K-POP** YouTube player
(Framelack, South Korea), with the footer hint
`YouTube embed • D-pad Down: app controls • BACK: guide`. Verified on this
player:

1. After the toolbar auto-hid, a **single D-pad Down** showed PowerTV's toolbar
   with the cyan selection ring on **Select channel**. No MENU/INFO press was
   needed.
2. D-pad **Up** hid the app toolbar and returned the key to YouTube. The UI
   hierarchy then contained YouTube's `Show player controls` node and no
   PowerTV toolbar.
3. D-pad Down entered the toolbar again; Right twice moved the ring from Select
   channel to **Mute**.
4. OK switched the toolbar to **Unmute audio** and the muted speaker icon. A
   second OK restored **Mute audio** and the original icon.
5. Left twice returned the ring to **Select channel**; OK returned to the
   guide.

The guide's filter icons are now **TV, Radio, YouTube, Favorite** from left to
right. After the test the guide showed YouTube selected, All
categories/letters/countries, blank search and **4,329 channels**, with All the
K-POP focused. The test made no channel, favorite, search or filter edits;
mute was toggled and restored. No recording was made and app data was not
cleared.

The 2.91 host suite passes **47 tests** (43 pure JVM); lint reports 0 errors and
25 warnings.

- [Single D-pad Down enters the toolbar on Select channel](tcl-android-tv/youtube-dpad-down-2.91.png)
- [Ring moved from Select channel to Mute](tcl-android-tv/youtube-dpad-mute-ring-2.91.png)
- [Muted state: Unmute audio and muted icon](tcl-android-tv/youtube-dpad-muted-2.91.png)
- [Left twice returned the ring to Select channel](tcl-android-tv/youtube-dpad-select-ring-2.91.png)
- [Guide after the D-pad flow, showing TV, Radio, YouTube, Favorite](tcl-android-tv/guide-after-dpad-2.91.png)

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

## Data and cleanup (2.89)

The guide was restored to its original view: search **`7on`**, **All channels**
filter and **3 channels** (`107one`, `237ONAIR`, `CH7on`). The ABC 13 favorite
state and the mute preference were restored. No channel was added, edited or
deleted, no recordings were made on the TV, and app data was not cleared. The
mic permission remained denied as found.

## Evidence (2.89)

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
