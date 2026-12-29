# PowerTV 2.75 — HONOR Magic 7 Pro device test

Date: **2026-12-29** (Asia/Bangkok)

| Item | Value |
|---|---|
| Device | HONOR Magic 7 Pro (`PTP-N49`, manufacturer `HONOR`) |
| Android | 17 |
| Display | 1280×2800, 560 dpi, portrait |
| Connection | Wireless ADB (`adb-AXUG025107000377-hiHbi5`) |
| Final release APK | `dist/PowerTV-kotlin-2.75.apk` (versionName 2.75, versionCode 275) |
| On-device APK SHA-256 | `886d0e52cf2ac6021cf692d0574b2b7e73161d677a13ebcdcff2cf7dfcdadc72` |
| Previous installed build | 2.71 (versionCode 271) |

`adb install -r PowerTV-kotlin-2.75.apk` returned **Success**. The installed
`base.apk` was read back and its SHA-256 matched the release artifact. Existing
app data was preserved.

## Results

| Area | Result | Evidence |
|---|---|---|
| Install and launch | Passed. 2.75 installed over 2.71 via ADB; the installed hash matched. The guide opened with the existing data and 44,615 channels. | [Guide after cleanup](honor-magic7-pro/guide-after-cleanup-2.75.png) |
| Editor accepts YouTube Clip URL | Passed. Added a temporary channel named `YT Clip Test` with Stream URL `https://www.youtube.com/clip/UgkxU2HSeGL_NvmDJ-nQJrlLwllwMDBdGZFs`. Validation accepted it, the channel appeared in a `YT Clip` search, and the editor help text mentioned YouTube video, Shorts, Clip and playlist URLs. | [Clip player UI nodes](honor-magic7-pro/youtube-clip-player-ui-2.75.txt) |
| YouTube Clip playback | **Passed.** The channel opened in the embedded YouTube player. The WebView accessibility tree showed YouTube title **The Ecstasy of Gold - (The Good, the Bad & the Ugly) - Harp Guitar Cover**, channel **Jamie Dupuis**, and **Replay Video**. The original video is 4:17, but the resolved Clip embed used `start=0&end=15`; the player reached its end and offered Replay instead of continuing through the full original video. `dumpsys audio` recorded the app's WebView audio player piid 16943 starting at 10:39:07 and stopping/releasing after the Clip. | [Clip player UI nodes](honor-magic7-pro/youtube-clip-player-ui-2.75.txt) |
| YouTube playlist playback | **Passed.** Added a temporary channel named `YT Playlist Test` with Stream URL `https://www.youtube.com/playlist?list=PL1tvQAnmA42ZqMId2hLmLXczhtz0vXn5G`. After opening it, Android's audio service showed the app's WebView player (piid 16951, uid 10447, pid 12128, AAudio) **state:started**, `usage=USAGE_MEDIA`, sample rate 48000. The audio focus request came from `org.chromium.content.browser.AudioFocusDelegate`; the playlist audio player was still started more than a minute later (started 10:40:54, verified 10:42:16). | [Playlist audio evidence](honor-magic7-pro/youtube-playlist-audio-2.75.txt) |
| Cleanup | Passed. Both temporary channels were deleted through **Options → Delete channel**, including the confirmation dialog. The guide returned to its original 44,615 channels, search was cleared, and app data was otherwise preserved. Temporary on-device dump/screenshot files were removed; the app was left on the guide. | [Guide after cleanup](honor-magic7-pro/guide-after-cleanup-2.75.png) |

## Notes

- The color screenshot API on the HONOR returned a black frame while the
  embedded YouTube/DRM WebView was active, so playback evidence is recorded as
  the WebView accessibility nodes and Android audio-service state instead.
- The Clip URL resolved through the app's `YouTubeClipResolver` to:

  `https://www.youtube-nocookie.com/embed/NiXD4xVJM5Y?autoplay=1&playsinline=1&rel=0&modestbranding=1&start=0&end=15`

- The Playlist URL was converted by `PlaybackResolver` to:

  `https://www.youtube-nocookie.com/embed/videoseries?list=PL1tvQAnmA42ZqMId2hLmLXczhtz0vXn5G&autoplay=1&playsinline=1&rel=0&modestbranding=1`

- No verifier, proxy, DNS or rotation settings were changed on this device.
