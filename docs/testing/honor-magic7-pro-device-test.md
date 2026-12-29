# HONOR Magic 7 Pro device test — PowerTV 2.80 / 2.81 / 2.82

Date: **2026-12-29** (Asia/Bangkok)

| Item | Value |
|---|---|
| Device | HONOR Magic 7 Pro (`PTP-N49`, manufacturer `HONOR`) |
| Android | 17 |
| Display | 1280×2800, 560 dpi, portrait |
| Connection | Wireless ADB (`adb-AXUG025107000377-hiHbi5`) |
| Final tested APK | `dist/PowerTV-kotlin-2.82.apk` (versionName 2.82, versionCode 282) |
| On-device APK SHA-256 | `0839abe4781e378e890fc162b1681f6cffe3f661821aa6407d5b5110a1ce150f` |
| Prior builds tested | 2.81 (automatic YouTube thumbnails), 2.80 (visible YouTube video), 2.75 (audio-only YouTube playback on this device) |

`adb install -r PowerTV-kotlin-2.82.apk` returned **Success** over 2.81.
The installed `base.apk` SHA-256 matched the final release artifact and existing
app data was preserved.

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
