# HONOR X7 device test — PowerTV 2.83 / 2.84 / 2.85 / 2.86 / 2.87 / 2.88 / 2.89 / 2.90 / 2.91 / 2.92 / 2.93

Date: **2026-12-29**; 2.91–2.93 retest **2026-12-30** (Asia/Bangkok)

| Item | Value |
|---|---|
| Device | HONOR X7 (`JMS-L09`, manufacturer `HONOR`) |
| Android | 15 / API 35 |
| Display | 800×1340, 240 dpi; portrait for the 2.83 tests, landscape for 2.84–2.93 |
| Connection | USB ADB (`AXVQJK6616C01594`) for earlier tests; wireless ADB (`192.168.1.138:37363`) for the final 2.89–2.93 retests |
| Final tested APK | `dist/PowerTV-kotlin-2.93.apk` (versionName 2.93, versionCode 293, build 43) |
| On-device APK SHA-256 (final) | `cfcbb0f4ad7d0c572eecb47bb823733a7016adf8cc88036818f8b7d7af44b48d` |
| Earlier 2.92 APK | `dist/PowerTV-kotlin-2.92.apk` (versionName 2.92, versionCode 292, build 42) |
| Earlier 2.92 on-device SHA-256 | `deaaa0c9525a60759f92aba6ad72bb1cdb70345c2b291b6a0f58d5dac123bb01` |
| Earlier 2.91 APK | `dist/PowerTV-kotlin-2.91.apk` (versionName 2.91, versionCode 291, build 41) |
| Earlier 2.91 on-device SHA-256 | `341bd66c7febfaab0e4d0186c969e2e87df184cadc4e7318ba6b5478355a20cd` |
| Earlier 2.90 APK | `dist/PowerTV-kotlin-2.90.apk` (versionName 2.90, versionCode 290, build 40) |
| Earlier 2.90 on-device SHA-256 | `a9cc2e389e98b8862fb4afe6ef918871c0d47b3743e802dd42cdb8250bb65ca3` |
| Earlier 2.89 builds tested | earlier `a187dd6b868c456c6b27a17c200e67e471b95890cea453ef195c854f9854ebea`; final `2e9d3b750683e0c7599ace13ccc445f5fc1a43e821b799016f95e3faf56830d1` |
| Baseline before testing | PowerTV 2.74 (versionCode 274), installed `base.apk` SHA-256 `b23d8271e563cc7648936d201c5a48d77d129592cb46445062813e8db054e773` |

`adb install -r` installed **2.82** over 2.74, **2.83** over 2.82, **2.84**
over 2.83, **2.85** over 2.84, **2.86** over 2.85, **2.87** over 2.86, **2.88**
over 2.87, and the earlier **2.89** build over 2.88. All returned **Success**, and the installed
`base.apk` SHA-256 matched the packaged release each time (2.82 `0839abe4…`,
2.83 `e72617fe…`, 2.84 `d998a235…`, 2.85 `cc8ff380…`, 2.86 `9101e710…`, 2.87
`8440db1c…`, 2.88 `fd3ddad3…`, earlier 2.89 `a187dd6b…`). App data was preserved; no
package data was cleared.

The final 2.89 APK
(`2e9d3b750683e0c7599ace13ccc445f5fc1a43e821b799016f95e3faf56830d1`) was
later installed over that 2.89 build via wireless ADB
(`192.168.1.138:37363`). Installation returned **Success**, app data was
preserved, and the installed `base.apk` SHA-256 matched the final package. The
2.89 final APK includes the Android TV remote-toolbar mode.

The **2.90** launcher-icon update
(`a9cc2e389e98b8862fb4afe6ef918871c0d47b3743e802dd42cdb8250bb65ca3`) was
later installed over the 2.89 build via wireless ADB with app data preserved.
Installation returned **Success**, the installed `base.apk` matched the final
package, and the X7 was left on the guide with **Favorites + TV**, **25
channels**, blank search.

The **2.91** filter-order update
(`341bd66c7febfaab0e4d0186c969e2e87df184cadc4e7318ba6b5478355a20cd`) was
later installed over 2.90 via wireless ADB with app data preserved.
Installation returned **Success**, and the installed `base.apk` matched the
2.91 package. By this retest the saved guide view had changed from the 2.90
icon-check state: it used search **`k-pop`**, **All channels** and **14
channels**. The 2.91 test preserved that view.

The **2.92** updater build
(`deaaa0c9525a60759f92aba6ad72bb1cdb70345c2b291b6a0f58d5dac123bb01`) was
installed over 2.91 via wireless ADB with app data preserved. It opened the
saved **Stingray Today's K-Pop** player and showed no update prompt while
GitHub's latest release was still 2.91.

The **2.93** guide-version update
(`cfcbb0f4ad7d0c572eecb47bb823733a7016adf8cc88036818f8b7d7af44b48d`) was
installed over 2.92 via wireless ADB with app data preserved.

Note (2.88): 2.88 was installed over 2.87 with data preserved and installed
hash `fd3ddad3944b0e6dd6a0dad2dda080438a603bca78dcdde81f8c366af41bec13`. The X7
then presented its lock screen, so the guide-footer UI check was not re-run on
this device; the PowerPOS-button removal was verified on the HONOR Magic 7 Pro
and in the Robolectric tests.

## 2.93 guide version label result

| Area | Result | Evidence |
|---|---|---|
| Install and identity | **Passed.** 2.93 (versionName 2.93, versionCode 293, build 43) installed over 2.92 with app data preserved; installed `base.apk` SHA-256 `cfcbb0f4ad7d0c572eecb47bb823733a7016adf8cc88036818f8b7d7af44b48d`. | On-device package dump and `sha256sum` |
| Version label | **Passed.** The compact guide header showed `v2.93` under the PowerTV wordmark. | [X7 guide version label](honor-x7/guide-version-2.93.png) |
| Preserved state | **Passed.** Search `k-pop`, All channels and 14 channels remained, as did the TV, Radio, YouTube, Favorite filter order. No channels, favorites, searches or filter selections were changed. | On-device UI hierarchy dump |

The 2.93 host suite passes **57 tests** (46 pure JVM) with lint **0 errors, 25
warnings**.

## 2.92 automatic update check result

| Area | Result | Evidence |
|---|---|---|
| Install and identity | **Passed.** 2.92 (versionName 2.92, versionCode 292, build 42) installed over 2.91 with app data preserved; installed `base.apk` SHA-256 `deaaa0c9525a60759f92aba6ad72bb1cdb70345c2b291b6a0f58d5dac123bb01`. | On-device package dump and `sha256sum` |
| Startup update check | **Passed.** It opened the saved Stingray Today's K-Pop player. With GitHub's newest release still 2.91, no update prompt appeared, so 2.92 is not offered to itself. | On-device UI hierarchy dump |
| Preserved state | **Passed.** Back returned to the guide with search `k-pop`, All channels, 14 channels and the TV, Radio, YouTube, Favorite order intact. No channels, favorites, searches or filter selections were changed. | On-device UI hierarchy dump |

The 2.92 host build passes **57 tests** (46 pure JVM) with lint **0 errors, 25
warnings**. The positive in-app update flow was exercised on the TCL Android
TV; see the [TCL report](tcl-android-tv-device-test.md).

## 2.91 guide filter order and YouTube D-pad entry result

| Area | Result | Evidence |
|---|---|---|
| Install and identity | **Passed.** 2.91 (versionName 2.91, versionCode 291, build 41) installed over 2.90 with app data preserved; installed `base.apk` SHA-256 `341bd66c7febfaab0e4d0186c969e2e87df184cadc4e7318ba6b5478355a20cd`. | On-device package dump and `sha256sum` |
| Guide filter order | **Passed.** The compact guide showed the icon-only filters left to right as **TV, Radio, YouTube, Favorite**. Their left edges were 18, 90, 162 and 234 px on the 1340×800 display. Tapping the moved YouTube badge selected it red (`checked=true`) and changed the heading to **YouTube channels · 2 channels**; tapping it again restored **All channels · 14 channels**. | [X7 guide icon order](honor-x7/guide-filter-order-2.91.png), UI hierarchy dumps |
| YouTube D-pad entry | **Passed.** The saved **All the K-POP** YouTube player opened with its favorite intact. A single D-pad Down opened PowerTV's toolbar with the ring on **Select channel**; OK on that icon returned to the guide. No MENU/INFO press was needed. | On-device UI hierarchy dump |
| Preserved state | **Passed.** Search `k-pop`, All categories/letters/countries, Sort: A–Z, All channels and 14 channels were preserved; All the K-POP remained focused. The temporary YouTube-filter toggle was restored, and no channel, favorite, search or filter selection was left changed. | On-device UI hierarchy dumps |

The 2.91 host build passes **47 tests** (43 pure JVM) with lint **0 errors, 25
warnings**.

## 2.90 adaptive launcher icon result

| Area | Result | Evidence |
|---|---|---|
| Install and identity | **Passed.** 2.90 (versionName 2.90, versionCode 290, build 40) installed over the final 2.89 build with app data preserved; installed `base.apk` SHA-256 `a9cc2e389e98b8862fb4afe6ef918871c0d47b3743e802dd42cdb8250bb65ca3`. | On-device package dump and `sha256sum` |
| Launcher icon | **Passed.** The manifest now uses `@mipmap/ic_launcher` / `@mipmap/ic_launcher_round` with an adaptive background and foreground for Android 8+, plus legacy mipmap icons. On the X7 (Android 15, Launcher3), the PowerTV icon in the app drawer rendered at the same tile size as neighboring app icons, with the larger TV/play mark filling the tile instead of the old shrunk legacy bitmap. | [X7 launcher icon](honor-x7/launcher-icon-2.90.png); [masked icon preview](../screenshots/launcher-icon-2.90-circle.png) |
| Preserved state | **Passed.** The guide remained on its original **Favorites + TV**, **25 channels**, blank search after the install and app relaunch. No channels, favorites, search text, filters or recordings were changed by the icon test. | On-device UI hierarchy dump |

The legacy mipmap set covers Android 6–7 (API 23–25), while Android 8+ uses
the adaptive icon. The TV banner and Android 12+ splash icon are unchanged.
The host build passes **47 tests** (43 pure JVM) with lint **0 errors, 25
warnings**.

## 2.89 unified YouTube toolbar result (earlier 2.89 build)

| Area | Result | Evidence |
|---|---|---|
| Unified toolbar and removed back arrows | **Passed.** 2.89 installed over 2.88 with app data preserved. While a YouTube piano channel played, the bottom row showed accent **Select channel**, **Mute**, **Capture TV screen** and **Record TV screen**, plus both favorite stars; there were **0** old `Back to guide` / `Back to channel selection` nodes. | [X7 unified toolbar](honor-x7/unified-toolbar-2.89.png) |
| Favorite in YouTube mode | **Passed.** Tapping the bottom Favorite icon changed both star icons to **Remove from favorites**; tapping it again restored **Add to favorites**. | On-device UI hierarchy dumps |
| Select channel and preserved state | **Passed.** Select channel returned to the guide with search `piano`, the YouTube filter selected and **3 channels** preserved. | On-device UI hierarchy dump |
| Mute control | **UI and state verified; audio-level check inconclusive on this device.** The YouTube player showed **Mute audio** and the host smoke test toggles Mute/Unmute. A 2.89 X7 recording made during a mute/unmute sequence had near-silent source audio throughout (about −53 dBFS even before mute), so it could not establish an audio-level change; that test clip was removed. Actual mute/unmute audio was verified on the HONOR Magic 7 Pro 2.89 recording. The user's existing `PowerTV_3HD_33_20261229_131950.mp4` remained untouched. | On-device checks; [Magic mute analysis](honor-magic7-pro/youtube-mute-audio-analysis-2.89.txt) |

The host smoke and landscape tests pass with **47 tests** (43 pure JVM) and
lint **0 errors, 19 warnings**. The 2.89 build was later updated by the 2.90
launcher-icon build described above.

## Final 2.89 remote-toolbar and YouTube result

The final APK was retested on the X7 after reconnecting it over wireless ADB.
The X7 is a phone, so MENU/INFO and D-pad/OK keys were dispatched through ADB
to exercise the final build's TV-remote toolbar path.

| Area | Result | Evidence |
|---|---|---|
| Install and hash | **Passed.** Final 2.89 installed over the earlier 2.89 build with app data preserved; versionCode 289 and installed `base.apk` SHA-256 `2e9d3b750683e0c7599ace13ccc445f5fc1a43e821b799016f95e3faf56830d1`. | On-device `sha256sum` and package dump |
| Direct and YouTube toolbars | **Passed.** Direct channel **PPTV 36** and YouTube live channel **ABC 13 Houston** both showed the same five bottom icons: Select channel, Favorite, Mute, Capture TV screen and Record TV screen. Both had **0** old back-arrow nodes. | On-device UI hierarchy dumps; [YouTube remote ring on Select channel](honor-x7/unified-toolbar-remote-select-2.89.png) |
| Favorite | **Passed.** With the remote ring on Favorite, OK removed the ABC 13 favorite (both stars became **Add to favorites**). A later remote-mode pass restored it (both stars back to **Remove from favorites**). | On-device UI hierarchy dumps |
| Mute | **UI and state passed.** D-pad Right selected Mute; OK showed **Unmute audio** with the muted volume icon. A second OK restored **Mute audio**. No new audio-level recording was made; the earlier X7 recording was near-silent and audio-level mute proof remains the Magic 7 Pro recording. | On-device dump; [remote ring on Mute](honor-x7/unified-toolbar-remote-mute-2.89.png) |
| Select channel and state | **Passed.** Left twice returned the ring to Select channel; OK returned to the guide with search `abc`, the YouTube filter selected and all **8 channels** preserved. The guide was then restored to its original **Favorites + TV**, **25 channels**, blank search; favorite and mute states were restored. No recordings or channel edits were made. | On-device UI hierarchy dumps |

The final APK's host regression suite is **47 tests** (43 pure JVM) with lint
**0 errors, 19 warnings**.

## 2.87 recording prompt result

| Area | Result | Evidence |
|---|---|---|
| Install and preserved state | **Passed.** 2.87 installed over 2.86 with app data preserved; installed hash matched `8440db1c…`. At the end of the test the guide showed the user's current search `yt pa` and the YouTube filter selected (**0 channels**); these were left unchanged. | On-device UI hierarchy dump |
| Screen-capture prompt | **Passed.** `RECORD_AUDIO` was already granted on the X7, so tapping **Record TV screen** opened Android 15's **Start recording or casting with PowerTV?** dialog directly (no microphone prompt). **Entire screen** was preselected in the capture selector and there was no single-app picker. The prompt was cancelled; no recording service started and no new MP4 was created. | [X7 full-display prompt](honor-x7/recording-full-display-prompt-2.87.png) |

The X7 was not used to record an audio test clip; the full audio-track
validation was done on the HONOR Magic 7 Pro. PowerTV 2.87 remains installed
and the X7 is left on the guide.

## 2.86 single player back arrow result

| Area | Result | Evidence |
|---|---|---|
| Duplicate top-left arrow removed | **Passed.** 2.86 installed over 2.85 and opened the YouTube `Soi Green Mango` channel. After waking the controls, the only back node was `Back to channel selection` at `[43,382][81,420]`; no `Back to guide` player button existed. The header began with the channel thumbnail and name, and the toolbar/footer remained. | [X7 player with single back arrow](honor-x7/player-single-back-2.86.png) |
| Navigation and cleanup | **Passed.** Tapping the left-middle arrow returned to the guide with the YouTube filter still selected and **27 channels**, blank search and no channel data changed. PowerTV 2.86 remains installed. The direct-mode **Select channel** button and the error-panel **Back to guide** button were left in place; the smoke test covers the error-panel flow. | On-device UI hierarchy dumps |

## 2.85 shared auto-hide and activity wake-up result

| Area | Result | Evidence |
|---|---|---|
| Toolbar and arrow auto-hide together | **Passed.** In landscape with the YouTube filter selected (**27 channels**), `Banyan Food Market` played in the WebView. After 8 seconds with no input, the toolbar, footer and both the top-left and left-middle arrows were gone: the UI hierarchy contained **0** `Back to guide` / `Back to channel selection` nodes. The same idle test on direct `3HD` playback also produced **0** back nodes, and its screenshot shows the video with no toolbar or arrow. | [YouTube controls hidden](honor-x7/player-controls-hidden-youtube-2.85.png), [direct controls hidden](honor-x7/player-controls-hidden-direct-2.85.png) |
| Mouse and touch wake-up | **Passed.** A mouse-wheel event (`adb shell input mouse scroll 1000 400 --axis SCROLL,-1`) brought the full toolbar, footer, top-left arrow and left-middle arrow back in both YouTube and direct players. Re-hiding and touching the YouTube video at (1000, 400) also restored the complete set. In the direct player, a tap while controls were visible hid them and a later tap on the hidden video showed them again; the side arrow still returned to the guide. | [YouTube after mouse activity](honor-x7/player-mouse-wake-youtube-2.85.png), [YouTube after touch](honor-x7/player-touch-wake-youtube-2.85.png), [direct toolbar](honor-x7/player-controls-visible-direct-2.85.png) |
| Pure hover-move path | **Passed in Robolectric; the device shell cannot inject it.** The X7's Android 15 `input` command rejects `HOVER_MOVE` with `Unknown action: HOVER_MOVE`, and the device exposes only a touchscreen (no physical mouse event node). On the host the smoke test dispatches both a mouse-source generic motion and an actual `ACTION_HOVER_MOVE` through the attached WebView; each restores the overlay without a click. | `MainActivitySmokeTest`; [Robolectric player](mi5/player-controls-wake-phone-2.85.png) |
| Cleanup and state | **Passed.** The test temporarily switched the YouTube filter off to play direct `3HD`, then restored it to **selected · 27 channels**, with the guide left open there. No channel, search or favourite data was changed. PowerTV 2.85 remains installed. | On-device UI hierarchy dumps |

Implementation: the toolbar/footer overlay and the left-middle arrow now use the
same `controlsVisible` state. `wakeControls()` shows both, increments a
throttled (250 ms) activity tick and resets the existing auto-hide delay
(5.5 seconds direct, 6.5 seconds YouTube). In direct mode a pointer observer
handles press/move/enter/scroll and preserves tap-to-hide via the controls
state at press time. The YouTube WebView observes touch, hover and generic
motion with listeners that return `false`, so YouTube's own controls still
receive the events. Player-handled hardware keys (for example MENU/INFO, media
keys and direct-mode D-pad) also wake the controls; keys consumed by the
YouTube WebView stay under YouTube's control. The existing top-left Back
button, bottom toolbar and left-middle arrow still call the same
`closePlayer()` action.

## 2.84 left-middle back icon result

| Area | Result | Evidence |
|---|---|---|
| Persistent back icon while controls hidden | **Passed.** The X7 was already in landscape and using the YouTube filter when the 2.84 session began. In the direct Amarin player, after the app controls auto-hid, the new round arrow was still visible at the middle of the left edge. In full-screen YouTube playback of `Banyan Food Market`, after the app controls disappeared, the arrow remained fixed at the left-middle edge while the YouTube video continued playing. | [Direct player, controls hidden](honor-x7/player-side-back-direct-2.84.png), [YouTube player, controls hidden](honor-x7/player-side-back-youtube-2.84.png) |
| Tap returns to channel selection | **Passed.** The arrow's accessibility node was `Back to channel selection` with bounds `[43,382][81,420]` on the 1340×800 display. Tapping its centre returned to the guide from both the direct and YouTube players. The guide kept the existing **YouTube channels** filter selected and showed **• 27 channels**, Page 1 of 1; no filter, search, favourites or channel data was changed by this test. | On-device UI hierarchy dumps |
| Automated coverage | **Passed.** `MainActivitySmokeTest` now opens a YouTube player, asserts the left-edge `Back to channel selection` button is displayed, and clicks it to verify the guide returns. The Robolectric screenshot shows the button with the player overlay visible alongside the pre-existing top-left Back and bottom controls. Full suite: 47 tests (43 pure JVM); lint 0 errors, 19 warnings. | [Robolectric player screenshot](mi5/player-side-back-phone-2.84.png) |

The 2.84 button is a 44 dp compact / 50 dp roomy circular `TvIconButton`
aligned to `CenterStart`, inset from the start-side safe drawing area. It is
placed above the player's auto-hiding controls and calls the same
`viewModel.closePlayer()` action as **Back to guide** and **Select channel**.
It was shown whenever the player had no error panel, including during YouTube
playback where the WebView owns most of the screen. At the end of the 2.84 test
PowerTV 2.84 remained installed and the X7 was left on the guide with the
user's existing YouTube filter still selected. That always-visible behavior was
superseded in 2.85 by the shared auto-hide described above.

## 2.83 YouTube filter and primary-URL result

| Area | Result | Evidence |
|---|---|---|
| YouTube icon filter | **Passed (2.82, still passed on 2.83).** With the saved location view showing **190 channels**, the new YouTube badge appeared immediately after TV / Radio / Favorite. Tapping it selected the badge in red (`checked=true`), changed the heading to **YouTube channels** and the count to **• 28 channels**, and showed real thumbnails on the cards. | [YouTube filter guide](honor-x7/youtube-filter-guide-2.83.png) |
| Untouched YouTube-only playback | **Passed (2.82).** `Banyan Food Market`, which has no editable direct URL and uses the imported YouTube source, played its live video in the WebView on this device. The app footer read **YouTube embed · use the player's on-screen controls · BACK: guide**. | [Banyan Food Market YouTube video](honor-x7/banyan-food-market-youtube-2.82.png) |
| Existing edited YouTube channel | **Found on 2.82; passed on 2.83.** On this X7, `13 Siam Thai` had its editable Stream URL changed to `https://youtu.be/0o0HeD840_U?si=…`, while the seed row's old HLS URL remained in the hidden `stream_urls` list. On 2.82 the YouTube filter matched it but playback selected direct ExoPlayer mode (D-pad controls) and stayed on the app spinner after 7 seconds. On 2.83, without editing the channel again, it opened the embedded YouTube player: header **13 Siam Thai**, YouTube controls **0:00 / 26:55** over the actual video, app footer **YouTube embed**, and logs `YouTube page finished layer=2 hardware=true` followed by `YouTube layer re-applied=2`. No crash or ANR appeared in logcat. | [Before, 2.82 spinner](honor-x7/13-siam-thai-direct-spinner-2.82.png), [after, 2.83 YouTube video](honor-x7/13-siam-thai-youtube-2.83.png), [playback log](honor-x7/playback-log-2.83.txt) |
| Persistence and cleanup | **Passed.** The YouTube filter selection survived the 2.82 → 2.83 update and relaunch and still showed **YouTube channels · 28 channels**. After testing, the badge was tapped off: it showed `checked=false`, the heading returned to **All channels**, the count to **• 190 channels**, the search stayed blank, and the guide returned to **Page 1 of 2**. No channels were added, deleted or saved during this test; the existing 2.74 data and the user's YouTube URL for `13 Siam Thai` were left intact. PowerTV 2.83 remains installed. | On-device UI hierarchy dumps and screenshots |

## 2.83 finding and fix

The seeded `13 Siam Thai` row has
`https://live.x2.co.th/live/13livetv-th.m3u8` in both `url` and `stream_urls`
and no YouTube list. The X7's saved row instead had the `youtu.be` URL in its
editable field. That made the guide's YouTube filter match it, but the old
imported HLS fallback was still present and `PlaybackResolver` added direct
attempts for it. `PlayerScreen` chooses direct mode whenever any direct attempt
exists, so the channel never reached its YouTube embed. The spinner did not
produce an error, so the existing direct → YouTube fallback on error was not
triggered. The untouched `Banyan Food Market` channel proved that WebView
YouTube playback itself worked on the X7.

The 2.83 fix:

- `PlaybackResolver.plan` checks whether the editable `channel.url` is a
  YouTube video, Shorts, live, embed, playlist or Clip link. If so, hidden
  `stream_urls` entries are only considered as YouTube embeds; non-YouTube
  direct fallbacks no longer create a direct plan or override the user's chosen
  YouTube primary URL. A direct primary URL still behaves exactly as before.
- `ChannelRepository.editableValues` clears the hidden imported
  `stream_urls`, `youtube_urls` and `youtube_url` values when the editable URL
  changes. Name, logo, category, country, language, group and HD edits keep
  the hidden fallbacks.
- Regression coverage adds
  `PlaybackResolverTest.primaryYouTubeUrlOverridesStaleHiddenDirectStreams`
  (video and Clip cases) and asserts in `ChannelRepositoryTest` that a
  name-only edit preserves hidden URLs while a URL edit clears them.

Full suite: **47 tests**, **43 pure JVM** (`PlaybackResolverTest` 15,
`ChannelRepositoryTest` 2); lint **0 errors, 19 warnings**. After the update,
the X7 guide was returned to **All channels** with the YouTube filter off.
The later 2.84 state is described above.
