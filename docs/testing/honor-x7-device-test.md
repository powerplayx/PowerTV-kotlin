# HONOR X7 device test — PowerTV 2.83 / 2.84

Date: **2026-12-29** (Asia/Bangkok)

| Item | Value |
|---|---|
| Device | HONOR X7 (`JMS-L09`, manufacturer `HONOR`) |
| Android | 15 / API 35 |
| Display | 800×1340, 240 dpi; portrait for the 2.83 tests, landscape for the 2.84 test |
| Connection | USB ADB (`AXVQJK6616C01594`) |
| Final tested APK | `dist/PowerTV-kotlin-2.84.apk` (versionName 2.84, versionCode 284) |
| On-device APK SHA-256 | `d998a235119c581415659bd151dac3bd40057480246c7d7fb4ecf43f2f46b370` |
| Baseline before testing | PowerTV 2.74 (versionCode 274), installed `base.apk` SHA-256 `b23d8271e563cc7648936d201c5a48d77d129592cb46445062813e8db054e773` |

`adb install -r` installed **2.82** over 2.74, **2.83** over 2.82, and **2.84**
over 2.83. All returned **Success**, and the installed `base.apk` SHA-256
matched the packaged release each time (2.82 `0839abe4…`, 2.83 `e72617fe…`,
2.84 `d998a235…`). App data was preserved; no package data was cleared.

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
It is shown whenever the player has no error panel, including during YouTube
playback where the WebView owns most of the screen. PowerTV 2.84 remains
installed; the X7 is left on the guide with the user's existing YouTube filter
still selected.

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
