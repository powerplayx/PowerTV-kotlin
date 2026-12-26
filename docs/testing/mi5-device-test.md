# PowerTV real-device test — Xiaomi Pad 5 (Mi 5 tablet)

Date: 2026-12-26

| | |
|---|---|
| Device | Xiaomi Pad 5 (`21051182G`, codename `nabu`) |
| Android | 13 / API 33 |
| Display | 2560×1600, density 360, landscape during the session |
| Connection | Wireless debugging (`adb-c5e9a38d-8tHF21`, 192.168.1.114:37579) |
| Final release APK | `dist/PowerTV-kotlin-2.57.apk` (versionName 2.57, versionCode 257) |
| On-device APK SHA-256 | `3ed0941442e686b016a062c001777f9483f0c12715fb7e7b83cc3b674cb015a8` |

The same SHA-256 was read back from the installed
`/data/app/.../com.powerplayx.powertv-.../base.apk` after installation.

The core guide/CRUD/playback workflow below was tested on the tablet during
development (pre-release build, versionName 3.0.0, versionCode 300). The
version scheme was then changed to `2.5 + build/100`; 2.50 was the first GitHub
release, 2.51 added the startup location country filter, 2.52 replaced the
player's text buttons with icon-only Previous channel / Select channel / Next
channel controls, 2.53 added a quick favourite star, 2.54 added visible Close
buttons to the channel options popup, 2.55 added a mute toggle icon to the
player bottom toolbar, 2.56 added TV / Radio filter chips, and **2.57** adds an
animated waveform / graphic-EQ visualizer for audio-only stations. The final
2.57 release is installed on the tablet (hash above); the location filter was
re-verified on launch, then a radio station was played from the Radio filter to
check the visualizer.

## Results

| Area | Result | Evidence |
|---|---|---|
| Install and launch | Passed. Initial launch copied the bundled 44,614-row database; subsequent launches opened the existing copy. The final 2.57 release installed over 2.56 and launched successfully with the location-detected Thailand filter and the **All types / TV / Radio** chip row. | [Final guide](mi5/final-guide.png) |
| Guide / server images | Passed. Real logos loaded for cards such as `&TV`, `+TV`, `.black`, `.red`, `.sci-fi`, `BBC` and `BBC Alba`; missing logos used the local placeholder. | [Final guide](mi5/final-guide.png), [BBC results](mi5/bbc-results.png) |
| Search | Passed. Tapping the search bar opens a dialog with the keyboard. Typing `BBC` produced 111 results; typing `Mi5` after adding a test channel produced one. Closing the dialog no longer leaves the keyboard above the guide. | [Search dialog](mi5/search-dialog.png), [BBC results](mi5/bbc-results.png) |
| Add channel | Passed. `Add channel` opened the editor; entered `Mi5 Test TV` and the Mux test HLS URL; saving returned to the guide with 44,615 channels. | [Add editor](mi5/add-channel-editor.png) |
| Edit channel | Passed. Opened the test card's ⋮ menu → Edit channel, changed the name to `Mi5 Test TV2`, and saved. The filtered guide showed the updated name. | — |
| Delete channel | Passed. ⋮ → Delete channel → confirmation removed the test row; the `Mi5` search then showed “No channels found”; Clear filters restored 44,614 channels. | — |
| HLS playback | Passed on 2.55. Thai channel `3HD` played full-screen (portrait). The bottom controls are icon-only: Previous channel, accent-coloured Select channel (TV icon), Next channel, Favourite star, then Mute audio (VolumeUp) — there is no pause or text-labelled control. Tapping Select channel returned to the guide with the Thailand filter still applied. | [Five-button player controls](mi5/player-controls-2.55.png) |
| Quick favourite (2.53) | Passed. While `3HD` was playing, tapping the bottom toolbar star added the favourite: both star icons filled gold and the “Added to favorites” pill appeared. Tapping the bottom star again removed it (outlined star, “Add to favorites” content description). The test favourite was removed before cleanup. | [Quick favourite active](mi5/player-favorite-quick-2.53.png) |
| Mute toggle (2.55) | Passed. Tapping the bottom VolumeUp icon while `3HD` played switched it to an accent-tinted VolumeOff icon and changed its content description to “Unmute audio”. Tapping again restored the VolumeUp icon and “Mute audio” label. The player was left unmuted. | [Muted toolbar](mi5/player-muted-2.55.png) |
| Channel options popup (2.54) | Passed. Opening ⋮ on `103 Like FM` showed the redesigned popup: a top-right **X** (`Close channel options`) and a wide bottom **Close** button, with the hint “Close or BACK closes”. Tapping the bottom Close dismissed the popup to the Thailand guide (191 channels, Favorites 0). Reopening and tapping the top-right X also dismissed it. | [Popup with Close buttons](mi5/channel-menu-close-2.54.png) |
| TV / Radio filter (2.56) | Passed. With Thailand active, the new chip row read **All types (191)**, **TV (155)**, **Radio (36)**. Tapping **Radio** switched the heading to **Radio channels** and listed **36 channels** (e.g. `103 Like FM`, `Cool Farenheit`, `Smooth FM 105.5`); tapping **TV** showed **TV channels** with **155 channels**; tapping **All types** restored **All channels · 191 channels**. | [Radio filter](mi5/filter-radio-2.56.png) |
| Audio-only visualizer (2.57) | Passed. From the Radio filter, `Cool Farenheit` played: the player showed the station logo and name, **AUDIO ONLY · LIVE RADIO**, two waveform ribbons and a 28-bar graphic equalizer instead of a video surface. Two captures 450 ms apart differed, confirming animation. `103 Like FM` returned a playback source error, but its TUNING IN stage and visualizer still rendered behind the error panel. | [Audio-only visualizer](mi5/audio-visualizer-2.57.png) |
| YouTube-only fallback | Passed. `Euronews Albania` opened in the WebView embed; logcat showed Chromium audio focus and an `AudioPlaybackConfiguration ... state:started` entry for PowerTV. Hardware BACK returned to the guide and stopped audio. The secure/DRM-protected video surface makes `screencap` black, so no useful screenshot exists for this case. | — |
| D-pad on guide | Passed. Injected D-pad keys moved the focus ring from the search bar to category chips, then cards; the ring was visible on the focused card. Focusing the search bar did not open the keyboard until activated. | [D-pad focus on card](mi5/dpad-card-focus.png) |
| Startup location: permission prompt | Passed. After `pm clear` + revoking approximate location, the first launch showed “Allow PowerTV to access this device’s approximate location?”. Tapping **While using the app** granted the permission and the app proceeded to detect Thailand. | [Permission prompt](mi5/location-permission-prompt.png) |
| Startup location: no favourites | Passed. With approximate location granted, no favourites and the tablet located in Thailand, the app opened with the 🇹🇭 **Thailand** country filter and **191 channels**. | [Thailand filter](mi5/location-country-th.png) |
| Startup location: favourites exist | Passed. Added one favourite, force-stopped and relaunched: location was **not** used, the guide opened with **All countries**, **All (44614)** and **Favorites (1)**. Removing the favourite and restarting applied **Thailand (191)** again. | — |
| Safety cleanup | The temporary `Mi5 Test TV` channel and test favourite were removed. The final 2.57 APK was removed from Download, temporary package-verifier settings were restored to unset, the player was left unmuted, and PowerTV was left on **All types** at the location-detected Thailand guide with **Favorites (0)**. | [Thailand filter](mi5/location-country-th.png) |

## Touch-mode note

This is a touchscreen tablet. Android reports `mInTouchMode=true` while it is
being driven by injected ADB input, and Compose ignores programmatic
`FocusRequester.requestFocus()` calls in touch mode. That suppresses the
automatic first-card focus and the player overlay's FocusRequester-based
Select channel button focus on this device. D-pad traversal on the guide (search → chips →
cards) still works after the first key press, and the player's OK/Enter select
channel, CH+/CH−, media keys and BACK handlers work through the root key
handler. A physical Android TV in non-touch mode is still the right final
check for couch-remote focus inside the full-screen player overlay.

## Build fixes found by this test

1. The `Sort: A–Z` label was truncated on the tablet's 1138dp-wide screen; the
   sort control is now wider.
2. Moving D-pad focus directly onto an inline search text field opened Gboard
   automatically. The inline search field was replaced by an `OK` search bar
   that opens a centered search dialog; the field is focused and the keyboard
   is requested only when the dialog opens. Closing the dialog hides the
   keyboard before dismissing its window.
3. The initial focus request was made in a separate retry effect. Each card
   now owns its `FocusRequester`, and the first visible card in
   non-touch/TV mode requests its own focus after it is attached.
4. The player overlay was restructured so the video focus surface and the
   overlay controls are siblings. The player keeps a FocusRequester path into
   the center Select channel icon for real TV remotes and also supports
   CH+/CH− zapping and hardware media keys.
5. `PickerDialog` and `SearchDialog` defer dismissal briefly after hiding the
   IME so Gboard does not linger above the guide.
6. In 2.52 the player's text Previous / Pause / Next row was replaced by
   icon-only Previous channel / Select channel / Next channel buttons. The
   Pause button was removed; Select channel returns to the guide. The hint now
   reads “OK: select channel”.
7. In 2.53 a quick favourite star was added to the bottom player toolbar. It
   uses the existing favourite toggle; the star is outlined when inactive and
   filled gold when active, with a visible “Added to favorites” confirmation.
8. In 2.54 the channel options popup gained a top-right **X** and a wide bottom
   **Close** button so it can be dismissed by tapping without knowing the BACK
   gesture. The footer hint now reads “Close or BACK closes”.
9. In 2.55 the player bottom toolbar gained a Mute toggle icon (VolumeUp /
   VolumeOff). It toggles the ExoPlayer volume between 1 and 0; the muted state
   is shown by the VolumeOff icon and accent tint with “Unmute audio” label.
10. In 2.56 the guide gained **All types / TV / Radio** filter chips above the
    categories. Radio uses `famelack_kind = 'radio'` or `cat = 'radio'`; TV is
    the non-radio complement. Live counts (44,614 / 18,015 / 26,599) follow the
    other active filters, and clear filters resets the selected type.
11. In 2.57 audio-only channels render a decorative animated waveform and
    graphic equalizer (28 bars) with the station logo/name in place of an empty
    `PlayerView`. `Channel.isAudioOnly` uses the same radio classification as
    the TV/Radio chips. No microphone/`RECORD_AUDIO` permission is needed.
