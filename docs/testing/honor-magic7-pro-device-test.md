# HONOR Magic 7 Pro device test — PowerTV 2.80 / 2.81 / 2.82 / 2.85 / 2.86 / 2.87 / 2.88 / 2.89 / 2.90

Date: **2026-12-29** (Asia/Bangkok)

## 2.91–2.93 not tested — device unreachable

On **2026-12-30** the Magic 7 Pro was not available for testing. Its mDNS name
`adb-AXUG025107000377-hiHbi5` did not resolve, `adb mdns services` listed no
services, and the last known ADB endpoints at `192.168.1.140` (ports `37183`
and `42915`) were refused. The device was not unlocked. Its last recorded
install remains 2.90; **2.91–2.93 could not be installed or visually checked**.
The all-device sweep is recorded in
[all-devices-2.93-sweep.md](all-devices-2.93-sweep.md).

| Item | Value |
|---|---|
| Device | HONOR Magic 7 Pro (`PTP-N49`, manufacturer `HONOR`) |
| Android | 17 |
| Display | 1280×2800, 560 dpi; landscape during the 2.85–2.89 tests |
| Connection | Wireless ADB (`adb-AXUG025107000377-hiHbi5`) |
| Tested APK (earlier 2.89 build) | PowerTV 2.89, versionName 2.89, versionCode 289, build 39 |
| On-device APK SHA-256 | `a187dd6b868c456c6b27a17c200e67e471b95890cea453ef195c854f9854ebea` |
| Prior builds tested | 2.88 (guide footer), 2.87 (recording sound), 2.86 (single back arrow), 2.85 (auto-hide/wake), 2.82 (YouTube filter), 2.81 (automatic YouTube thumbnails), 2.80 (visible YouTube video), 2.75 (audio-only YouTube playback on this device) |

`adb install -r PowerTV-kotlin-2.89.apk` returned **Success** over 2.88.
The installed `base.apk` SHA-256 matched the then-packaged release artifact and
existing app data was preserved.

The final 2.89 package now has SHA-256
`2e9d3b750683e0c7599ace13ccc445f5fc1a43e821b799016f95e3faf56830d1`; it adds
the Android TV remote-toolbar navigation verified on the TCL TV. The Magic 7
Pro was offline before that final package could be reinstalled, so the device
results in this report are from the earlier 2.89 build above.

## 2.90 launcher-icon install

| Area | Result | Evidence |
|---|---|---|
| Install and identity | **Installed.** The 2.90 launcher-icon build (versionName 2.90, versionCode 290, build 40) installed over the earlier 2.89 build with app data preserved. Installed `base.apk` SHA-256 `a9cc2e389e98b8862fb4afe6ef918871c0d47b3743e802dd42cdb8250bb65ca3`. | On-device package dump and `sha256sum` |
| Launcher icon visual check | **Not performed.** The Magic 7 Pro was on its lock screen after installation and was not unlocked. Its earlier 2.89 unified-toolbar, mute and remote-mode results below remain valid for the earlier 2.89 build. | Device was locked |

The 2.90 change is the adaptive launcher icon; no player or guide behavior was
changed from the 2.89 builds tested above.

## 2.89 unified player toolbar and YouTube mute result

| Area | Result | Evidence |
|---|---|---|
| Unified toolbar and removed back arrows | **Passed.** In a YouTube player the bottom row showed the same five icons as direct playback: accent **Select channel**, **Favorite**, **Mute**, **Capture TV screen**, **Record TV screen**. The header also had its favorite star. There were **0** old `Back to guide` / `Back to channel selection` nodes; the top-left and left-middle back arrows had been removed. | [Magic unified toolbar](honor-magic7-pro/unified-toolbar-2.89.png) |
| Favorite in YouTube mode | **Passed.** Tapping the bottom Favorite icon changed both the bottom and header icons to **Remove from favorites**; tapping it again restored **Add to favorites**. | On-device UI hierarchy dumps |
| YouTube mute audio | **Passed.** A 10.194-second recording of the playing music contained `vide` and `soun`. Per 0.5-second RMS windows: −22.0, −20.6, −19.3, −19.9, −19.6, −18.3, −19.6, −21.9 dBFS (unmuted), then five consecutive windows of exact digital silence (mute active), then −25.9, −20.2, −25.2, −26.1, −25.7, −24.4, −27.3, −28.3 dBFS after unmute. The app returned to the **Mute audio** icon. | [YouTube mute audio analysis](honor-magic7-pro/youtube-mute-audio-analysis-2.89.txt) |
| Select channel and preserved state | **Passed.** Tapping Select channel returned to the guide with the user's current search `ไม่` and the YouTube filter selected, **1 channel**, preserved. The Magic test recording was removed after analysis. | On-device UI hierarchy dumps |

The mute button sends `mute`/`unMute` commands to the YouTube iframe through
the `enablejsapi=1` postMessage interface and uses the same saved mute state as
direct ExoPlayer playback. The host smoke test verifies the same five-icon
toolbar in YouTube mode, toggles Mute/Unmute, checks that neither old back
button exists, and uses Select channel to return to the guide. Full suite:
**47 tests** (43 pure JVM); lint **0 errors, 19 warnings**. The tested 2.89
build remains installed on the Magic 7 Pro.

## 2.88 guide PowerPOS button removal result

| Area | Result | Evidence |
|---|---|---|
| Button removal | **Passed.** The guide footer now ends with the previous/next pager row; the `Try PowerPOS — sign up by email` button and its `uriHandler`/URL constant were removed. The UI hierarchy contained **0** `Try PowerPOS` nodes. | [Guide without PowerPOS button](honor-magic7-pro/guide-without-powerpos-2.88.png) |
| Preserved state | **Passed.** 2.88 installed over 2.87 with app data preserved. The test opened the guide with its current YouTube filter selected and **28 channels**; that view, the cards and thumbnails were unchanged. The app was left on the guide. | On-device UI hierarchy dump |

The host smoke test and the 892×412 dp phone-landscape test now assert that the
`Try PowerPOS — sign up by email` text does not exist. Full suite: **47 tests**
(43 pure JVM), lint **0 errors, 19 warnings**. The X7 received 2.88 too, but
its guide UI check was blocked by the lock screen; button removal was verified
on the Magic 7 Pro and in the Robolectric tests.

## 2.87 screen recording with sound result

| Area | Result | Evidence |
|---|---|---|
| Original silent recording / cause | **Found.** The user's pre-fix `PowerTV_yt_palmmy_20261229_130106.mp4` (1,835,446 bytes) had exactly one MP4 handler, `vide`; there was no `soun` track, and ffmpeg reported no audio stream. `android.permission.RECORD_AUDIO` was `granted=false`. The record button opened screen capture without asking for audio permission, and `ScreenRecorder.createAudioCapture()` returned null, so the AAC track was skipped silently. | [Audio analysis](honor-magic7-pro/recording-audio-analysis-2.87.txt) |
| Permission prompt | **Passed.** After revoking `RECORD_AUDIO` again on the final 2.87 build, tapping **Record TV screen** showed Android's **Allow PowerTV to record audio?** prompt with **While using the app**, **Only this time**, and **Don't allow**. Choosing **While using the app** immediately led to the screen-capture prompt. The permission is used for `AudioPlaybackCapture`, not microphone input. | [Microphone prompt](honor-magic7-pro/recording-mic-permission-2.87.png) |
| Full-display screen prompt | **Passed.** The intermediate Android 17 prompt defaulted to **A single app** and its picker listed only File Manager+ and YouTube, not PowerTV itself. The final 2.87 requests full-display capture on Android 14+; its prompt preselected **Entire screen** and displayed **A single app — Option disabled for "PowerTV"**. The X7 on Android 15 also pre-selected Entire screen in its capture dialog. | [Final full-display prompt](honor-magic7-pro/recording-full-display-prompt-2.87.png), [intermediate single-app prompt](honor-magic7-pro/recording-single-app-prompt-intermediate-2.87.png), [X7 prompt](honor-x7/recording-full-display-prompt-2.87.png) |
| Recorded audio | **Passed.** A final 2.87 clip of the playing `yt palmmy` PALMY video (`PowerTV_yt_palmmy_20261229_131436.mp4`, 3,033,332 bytes) contained both `vide` and `soun`. ffmpeg decoded **14.443 s** of stereo AAC at 44.1 kHz with peak **−4.89 dBFS** and RMS **−18.5 dBFS**. An earlier diagnostic with permission granted produced 20.132 s of stereo audio at peak −4.94 / RMS −18.5 dBFS. | [Audio analysis](honor-magic7-pro/recording-audio-analysis-2.87.txt) |
| Repeat recording / cancellation | **Passed.** With `RECORD_AUDIO` already granted, a later Record tap opened the screen-capture prompt directly (no microphone prompt). Tapping Deny returned to PowerTV, no `ScreenRecordingService` was active, and no new file appeared. | On-device service list and DCIM/PowerTV listing |
| Guard and cleanup | **Passed.** The host smoke test denies `RECORD_AUDIO`, clicks Record TV screen, asserts the microphone permission request and the warning that no silent recording was started. If audio capture still cannot initialize after permission, the recorder now throws a clear error and removes the partial file instead of silently producing video-only output. PowerTV 2.87 remains installed; `RECORD_AUDIO` is granted and the app is left on the guide with `yt pa` / **All channels · 1 channels** and `yt palmmy`. Test clips `…130450`, `…131035` and `…131436` were removed; the user's original `…130106` clip was left untouched. | On-device checks |

The full suite is **47 tests** (43 pure JVM) with **0 lint errors and 19
warnings**. The Magic 7 Pro now has microphone permission granted for
PowerTV, so subsequent recordings go straight to the screen-capture prompt.

## 2.86 single player back arrow result

| Area | Result | Evidence |
|---|---|---|
| Duplicate top-left arrow removed | **Passed.** With `yt palmmy` playing, the only back node in the player was `Back to channel selection` at `[100,597][188,685]`; no `Back to guide` player button was present. The header began with the channel thumbnail and name instead of a back arrow, and the existing toolbar and favorite star were unchanged. | [yt palmmy player with single back arrow](honor-magic7-pro/player-single-back-2.86.png) |
| Navigation, data and prior behavior | **Passed.** Tapping the left-middle arrow returned to the guide with search `yt pa`, **All channels · 1 channels** and `yt palmmy` preserved. The controls still auto-hid before a mouse-wheel event restored the toolbar and left-middle arrow. No crashes or ANRs appeared in logcat. | On-device UI hierarchy dumps |

The 2.86 change removes only the normal-player top-left `Back to guide` button.
The round left-middle arrow is now the sole player back arrow. The direct-mode
bottom **Select channel** action and the centered error-panel **Back to guide**
button remain. The host smoke test now asserts that no top-left `Back to guide`
content-description exists while the left-middle arrow is shown; its existing
error-panel flow still clicks the panel's `Back to guide` button. PowerTV 2.86
remains installed; the Magic 7 Pro was left on the guide with `yt pa` preserved.

## 2.85 auto-hide, wake-up and YouTube filter result

| Area | Result | Evidence |
|---|---|---|
| Installation and preserved state | **Passed.** 2.85 was installed over 2.82; the installed `base.apk` hash matched `cc8ff380…`. The existing `yt palmmy` channel and search `yt pa` were preserved: the guide showed **All channels · 1 channels** with `yt palmmy` at the same position. | On-device UI hierarchy dumps |
| YouTube Mix playback | **Passed.** The app reopened `yt palmmy` and played the real PALMY video (`ซ่อนกลิ่น - PALMY [Official Audio]`) with YouTube controls at **0:03 / 4:12**. The header showed the channel thumbnail, the top-left Back, favorite star, the new left-middle arrow and capture/record buttons, with the footer **YouTube embed · use the player's on-screen controls · BACK: guide**. No crash or ANR appeared in logcat. | [yt palmmy player](honor-magic7-pro/player-yt-palmmy-2.85.png) |
| Auto-hide | **Passed on clean idle runs.** After 8 seconds with no input, both **Back to guide** and **Back to channel selection** were absent (0 back nodes) and the toolbar/footer were hidden. One early pass after shell-injected mouse input still showed the controls at the next 8-second check; a fresh player open and repeated clean idle checks after mouse, touch and MENU all hid both correctly. The shell's synthetic mouse may have produced delayed hover/motion activity; no deterministic timer failure was reproduced. | [Controls hidden](honor-magic7-pro/player-controls-hidden-2.85.png) |
| Mouse and touch wake-up | **Passed.** A mouse-wheel event (`adb shell input mouse scroll 1800 700 --axis SCROLL,-1`) restored the top-left arrow at `[145,118][226,199]`, the left-middle arrow at `[100,597][188,685]`, the toolbar and the footer. After another clean 8-second idle, the controls were hidden again. Touching the video at `(2000,700)` from that hidden state restored both back arrows; another 8-second idle hid them again. | [Mouse wake](honor-magic7-pro/player-mouse-wake-2.85.png), [touch wake](honor-magic7-pro/player-touch-wake-2.85.png) |
| Hardware-key boundary | **Verified.** With the YouTube WebView focused and controls hidden, `DPAD_UP` did not wake the PowerTV controls (the WebView consumed it), while `KEYCODE_MENU` did restore the toolbar and both arrows. This is why the documentation now says player-handled keys (MENU/INFO, media, CH+/− and direct-mode D-pad) wake the overlay, while keys consumed by the YouTube WebView stay with YouTube. | On-device UI hierarchy dumps |
| Side arrow, filter and cleanup | **Passed.** Tapping the left-middle arrow at `(144,641)` returned to the guide with search `yt pa`, **All channels · 1 channels** and `yt palmmy` preserved. Tapping the YouTube badge selected it in red with `checked=true`; the heading became **YouTube channels · 1 channels** and `yt palmmy` remained. Tapping the badge off restored **All channels · 1 channels** and the search. No channel, search or favorite data was changed; PowerTV 2.85 remains installed and the app is left on the guide. | [YouTube filter selected](honor-magic7-pro/youtube-filter-2.85.png), [restored guide](honor-magic7-pro/youtube-guide-2.85.png) |

Android's `input` shell rejects `HOVER_MOVE` as an unknown action, so the pure
hover-move path is covered by the Robolectric WebView event test rather than
shell injection; on the Magic 7 Pro mouse-wheel and touch activity restored the
controls. The host suite has **47 tests** (43 pure JVM) and lint **0 errors, 19
warnings**.

## 2.82 YouTube icon filter result

| Area | Result | Evidence |
|---|---|---|
| Icon-only YouTube filter | **Passed.** The filter row shows a new YouTube badge immediately after TV / Radio / Favorite. Tapping it selected the icon in red and exposed its checked accessibility state (`checked=true`). | [YouTube filter guide](honor-magic7-pro/youtube-filter-guide-2.82.png) |
| Filtering and title | **Passed.** With the existing search `yt pa` still active, the filter matched the user's existing channel `yt palmmy`. The heading changed to **YouTube channels** with count **• 1 channels** and the card remained visible. The YouTube-primary seed predicate selects **4,329** of the 44,614 seed rows. | [YouTube filter guide](honor-magic7-pro/youtube-filter-guide-2.82.png) |
| Mix (`RD…`) thumbnail | **Passed.** `yt palmmy` uses a YouTube Mix playlist (`list=RDEMdIMzeyhksXSb2kk320xbtA`). oEmbed returned 404 for that Mix, so the resolver fetched the playlist page with `&playnext=1`, parsed the first video ID (`sY-On3f-WfA`) and loaded its `hqdefault.jpg`. The filtered guide card showed the real first-video thumbnail instead of the placeholder. | [YouTube filter guide](honor-magic7-pro/youtube-filter-guide-2.82.png) |
| Persistence and data safety | **Passed.** The filter toggle was persisted as `filter_youtube_only`. Tapping the badge again returned the heading to **All channels** and preserved the user's `yt pa` search. No channels were added or deleted; the existing `yt palmmy` channel and its playlist URL were left intact. | On-device UI hierarchy dump |

The YouTube filter is covered by a pure JVM SQL predicate test, a Robolectric
catalogue test asserting 4,329 total / 100 first-page channels, the smoke test
toggling the icon on and off, and a phone-landscape layout check. The Mix page
fallback has a JVM parsing test and a live host check of the first video and
its thumbnail (HTTP 200). Full suite: **46 tests**, **42 pure JVM**; lint
**0 errors, 19 warnings**.

## 2.81 automatic YouTube thumbnail result

| Area | Result | Evidence |
|---|---|---|
| Clip channel image | **Passed.** Added `YT Thumb Clip` with `https://www.youtube.com/clip/UgkxU2HSeGL_NvmDJ-nQJrlLwllwMDBdGZFs` and left the Logo field blank. The guide card automatically displayed the guitar video's YouTube thumbnail (cropped to fill the card image area) instead of the placeholder. | [YouTube thumbnail guide](honor-magic7-pro/youtube-thumbnails-guide-2.81.png) |
| Playlist channel image | **Passed.** Added `YT Thumb Playlist` with `https://www.youtube.com/playlist?list=PL1tvQAnmA42ZqMId2hLmLXczhtz0vXn5G` and left the Logo field blank. The card automatically showed the playlist's first-video artwork thumbnail from YouTube oEmbed. | [YouTube thumbnail guide](honor-magic7-pro/youtube-thumbnails-guide-2.81.png) |
| Cleanup | **Passed.** Deleted both temporary channels through Options -> Delete channel; the cleared guide returned to its original **44,615 channels**, and temporary on-device dump/screenshot files were removed. 2.81 remains installed. | [Guide after cleanup](honor-magic7-pro/guide-after-cleanup-2.81.png) |

The 2.81 resolver is covered by two extra JVM tests (44 total, 40 pure JVM):
plain video forms resolve immediately to
`https://i.ytimg.com/vi/<videoId>/hqdefault.jpg`, playlists and clips defer to
the asynchronous resolver, and oEmbed thumbnails are extracted only from
YouTube-hosted thumbnail URLs. Explicit logos/captures still take priority.

## 2.80 video-rendering result

| Area | Result | Evidence |
|---|---|---|
| YouTube Clip — visible video | **Passed.** Added a temporary `YT Clip Test` channel with `https://www.youtube.com/clip/UgkxU2HSeGL_NvmDJ-nQJrlLwllwMDBdGZFs`. The final 2.80 build showed the actual guitar video frame in a 16:9 player, centred vertically on the portrait screen, with YouTube controls showing **0:03 / 4:18**. This was confirmed by a real `adb screencap` image, not audio state alone. | [Visible Clip video](honor-magic7-pro/youtube-clip-visible-2.80.png) |
| Clip timing | **Passed.** The requested embed was `start=0&end=15` seconds. DevTools measured the underlying video element at `currentTime=15.000612 s` against a source duration of `257.241 s`; at the end the screenshot shows YouTube's Replay overlay. | [Clip end / Replay](honor-magic7-pro/youtube-clip-ended-2.80.png), [DOM measurements](honor-magic7-pro/youtube-video-dom-2.80.txt) |
| YouTube playlist — visible video | **Passed.** Added `YT Clip Playlist Test` with `https://www.youtube.com/playlist?list=PL1tvQAnmA42ZqMId2hLmLXczhtz0vXn5G`. The final build showed the playlist's video artwork visibly centred in the same 16:9 player area. Audio service showed the app's WebView player active. | [Visible playlist video](honor-magic7-pro/youtube-playlist-visible-2.80.png), [audio evidence](honor-magic7-pro/youtube-playlist-audio-2.75.txt) |
| Cleanup | **Passed.** Deleted all three temporary channels (`YT Clip Test`, `YT Video Test`, `YT Clip Playlist Test`) through **Options → Delete channel**; returned the cleared guide to its original **44,615 channels**. Temporary on-device dump/screenshot files were removed. The app was left on the guide with 2.80 installed. | [Guide after cleanup](honor-magic7-pro/guide-after-cleanup-2.80.png) |

## Root cause and fix

- **Why 2.75 was audio-only:** the embedded YouTube page loaded and played
  audio, but its video was black on the Honor. Chromium can put a playing
  video on a system overlay under the app window; if that overlay is not
  shown the player box stays black while audio works. The 2.76-2.79 fix
  attempts also exposed a separate WebView CSS quirk: on this Honor
  (WebView 159.0.8154.107, Android 17) the wrapper's `html`/`body`/`vh`
  height rules computed to **0 px** for the iframe. DevTools measured
  `iframe.getBoundingClientRect()` as width `365.0`, height `0.0` while the
  underlying `<video>` decoded correctly. A 0 px-tall iframe still plays
  sound but can never show a frame.
- **2.80 fix:** the wrapper now sets the iframe dimensions from
  `window.innerWidth` / `window.innerHeight` in explicit device pixels:
  16:9 (`height = round(width * 9 / 16)`) centred vertically in portrait,
  full height in landscape, with a resize handler. The iframe measured
  **365×205 CSS px** at 3.5× DPR = **1280×720 physical px**, positioned at
  y=1043–1760.
- The WebView is kept on `View.LAYER_TYPE_HARDWARE` in the factory, in
  `AndroidView.update`, and re-applied after `onPageFinished`; it has a
  `WebChromeClient` granting `RESOURCE_PROTECTED_MEDIA_ID`, and the manifest
  sets `android:hardwareAccelerated="true"`. These cover Android WebView's
  video-surface overlay path on devices like this one.
- DevTools on the matching diagnostic build measured the video element while
  playing: `paused=false`, `currentTime=11.612554 s`, `duration=257.241 s`,
  `videoWidth=1280`, `videoHeight=720`, `readyState=4`.
- A temporary diagnostic hook (`WebView.setWebContentsDebuggingEnabled(true)`)
  was used only for measurement and removed from the shipped 2.80 APK.

## Correction to the 2.75 test

An earlier 2.75 report marked YouTube Clip/playlist playback as passed based
on the YouTube accessibility tree and active audio. That was incomplete: audio
played and the UI existed, but the video area was actually black/0 px tall on
this Honor. The 2.80 result above supersedes it with visible real video frames.

## Evidence files

- `youtube-clip-visible-2.80.png` — final 2.80, Clip playing with visible video
- `youtube-clip-ended-2.80.png` — final 2.80, Clip end / Replay overlay
- `youtube-playlist-visible-2.80.png` — final 2.80, playlist artwork/video visible
- `youtube-video-dom-2.80.txt` — DevTools iframe geometry and `<video>` state
- `guide-after-cleanup-2.80.png` — guide restored after deleting test channels
