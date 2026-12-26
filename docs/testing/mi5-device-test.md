# PowerTV real-device test — Xiaomi Pad 5 (Mi 5 tablet)

Date: 2026-12-26

| | |
|---|---|
| Device | Xiaomi Pad 5 (`21051182G`, codename `nabu`) |
| Android | 13 / API 33 |
| Display | 2560×1600, density 360, landscape during the session |
| Connection | Wireless debugging (`adb-c5e9a38d-8tHF21`, 192.168.1.114:37579) |
| Final release APK | `dist/PowerTV-kotlin-2.51.apk` (versionName 2.51, versionCode 251) |
| On-device APK SHA-256 | `7014045ee2334b457bf7474c748e4451a15ca8a73c2fb82666f4bd394ada9234` |

The same SHA-256 was read back from the installed
`/data/app/.../com.powerplayx.powertv-.../base.apk` after installation.

The core guide/CRUD/playback workflow below was tested on the tablet during
development (pre-release build, versionName 3.0.0, versionCode 300). The
version scheme was then changed to `2.5 + build/100`; 2.50 was the first GitHub
release and **2.51** adds the startup location country filter. The final 2.51
release is installed on the tablet (hash above) and the location flow was tested
end-to-end on it.

## Results

| Area | Result | Evidence |
|---|---|---|
| Install and launch | Passed. Initial launch copied the bundled 44,614-row database; subsequent launches opened the existing copy. The final 2.51 release installed over 2.50 and launched successfully. | [Final guide](mi5/final-guide.png) |
| Guide / server images | Passed. Real logos loaded for cards such as `&TV`, `+TV`, `.black`, `.red`, `.sci-fi`, `BBC` and `BBC Alba`; missing logos used the local placeholder. | [Final guide](mi5/final-guide.png), [BBC results](mi5/bbc-results.png) |
| Search | Passed. Tapping the search bar opens a dialog with the keyboard. Typing `BBC` produced 111 results; typing `Mi5` after adding a test channel produced one. Closing the dialog no longer leaves the keyboard above the guide. | [Search dialog](mi5/search-dialog.png), [BBC results](mi5/bbc-results.png) |
| Add channel | Passed. `Add channel` opened the editor; entered `Mi5 Test TV` and the Mux test HLS URL; saving returned to the guide with 44,615 channels. | [Add editor](mi5/add-channel-editor.png) |
| Edit channel | Passed. Opened the test card's ⋮ menu → Edit channel, changed the name to `Mi5 Test TV2`, and saved. The filtered guide showed the updated name. | — |
| Delete channel | Passed. ⋮ → Delete channel → confirmation removed the test row; the `Mi5` search then showed “No channels found”; Clear filters restored 44,614 channels. | — |
| HLS playback | Passed. The added Mux HLS stream played full-screen (Big Buck Bunny video frames visible). The custom Previous / Pause / Next overlay rendered, and D-pad Center paused playback (the button changed to Play). | [HLS playing](mi5/hls-playback.png), [controls](mi5/player-controls.png) |
| YouTube-only fallback | Passed. `Euronews Albania` opened in the WebView embed; logcat showed Chromium audio focus and an `AudioPlaybackConfiguration ... state:started` entry for PowerTV. Hardware BACK returned to the guide and stopped audio. The secure/DRM-protected video surface makes `screencap` black, so no useful screenshot exists for this case. | — |
| D-pad on guide | Passed. Injected D-pad keys moved the focus ring from the search bar to category chips, then cards; the ring was visible on the focused card. Focusing the search bar did not open the keyboard until activated. | [D-pad focus on card](mi5/dpad-card-focus.png) |
| Startup location: permission prompt | Passed. After `pm clear` + revoking approximate location, the first launch showed “Allow PowerTV to access this device’s approximate location?”. Tapping **While using the app** granted the permission and the app proceeded to detect Thailand. | [Permission prompt](mi5/location-permission-prompt.png) |
| Startup location: no favourites | Passed. With approximate location granted, no favourites and the tablet located in Thailand, the app opened with the 🇹🇭 **Thailand** country filter and **191 channels**. | [Thailand filter](mi5/location-country-th.png) |
| Startup location: favourites exist | Passed. Added one favourite, force-stopped and relaunched: location was **not** used, the guide opened with **All countries**, **All (44614)** and **Favorites (1)**. Removing the favourite and restarting applied **Thailand (191)** again. | — |
| Safety cleanup | The temporary `Mi5 Test TV` channel and test favourite were removed. The final 2.51 APK was removed from Download, temporary package-verifier settings were restored to unset, and PowerTV was relaunched with the location-detected Thailand filter. | [Thailand filter](mi5/location-country-th.png) |

## Touch-mode note

This is a touchscreen tablet. Android reports `mInTouchMode=true` while it is
being driven by injected ADB input, and Compose ignores programmatic
`FocusRequester.requestFocus()` calls in touch mode. That suppresses the
automatic first-card focus and the player overlay's FocusRequester-based
button-row focus on this device. D-pad traversal on the guide (search → chips →
cards) still works after the first key press, and the player's Center
play/pause, CH+/CH−, media keys and BACK handlers work through the root key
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
   the Pause button for real TV remotes and also supports direct root-key
   play/pause and CH+/CH− zapping.
5. `PickerDialog` and `SearchDialog` defer dismissal briefly after hiding the
   IME so Gboard does not linger above the guide.
