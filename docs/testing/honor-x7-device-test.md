# HONOR X7 device test — PowerTV 2.83

Date: **2026-12-29** (Asia/Bangkok)

| Item | Value |
|---|---|
| Device | HONOR X7 (`JMS-L09`, manufacturer `HONOR`) |
| Android | 15 / API 35 |
| Display | 800×1340, 240 dpi, portrait during this session |
| Connection | USB ADB (`AXVQJK6616C01594`) |
| Final tested APK | `dist/PowerTV-kotlin-2.83.apk` (versionName 2.83, versionCode 283) |
| On-device APK SHA-256 | `e72617fe0810decc0e3d63f925f5be4674bd10821cddef2fb98519c514bdd1ea` |
| Baseline before testing | PowerTV 2.74 (versionCode 274), installed `base.apk` SHA-256 `b23d8271e563cc7648936d201c5a48d77d129592cb46445062813e8db054e773` |

`adb install -r` installed **2.82** over 2.74 and then **2.83** over 2.82.
Both returned **Success**, and the installed `base.apk` SHA-256 matched the
packaged release each time. App data was preserved; no package data was
cleared.

## Result

| Area | Result | Evidence |
|---|---|---|
| YouTube icon filter | **Passed (2.82, still passed on 2.83).** With the saved location view showing **190 channels**, the new YouTube badge appeared immediately after TV / Radio / Favorite. Tapping it selected the badge in red (`checked=true`), changed the heading to **YouTube channels** and the count to **• 28 channels**, and showed real thumbnails on the cards. | [YouTube filter guide](honor-x7/youtube-filter-guide-2.83.png) |
| Untouched YouTube-only playback | **Passed (2.82).** `Banyan Food Market`, which has no editable direct URL and uses the imported YouTube source, played its live video in the WebView on this device. The app footer read **YouTube embed · use the player's on-screen controls · BACK: guide**. | [Banyan Food Market YouTube video](honor-x7/banyan-food-market-youtube-2.82.png) |
| Existing edited YouTube channel | **Found on 2.82; passed on 2.83.** On this X7, `13 Siam Thai` had its editable Stream URL changed to `https://youtu.be/0o0HeD840_U?si=…`, while the seed row's old HLS URL remained in the hidden `stream_urls` list. On 2.82 the YouTube filter matched it but playback selected direct ExoPlayer mode (D-pad controls) and stayed on the app spinner after 7 seconds. On 2.83, without editing the channel again, it opened the embedded YouTube player: header **13 Siam Thai**, YouTube controls **0:00 / 26:55** over the actual video, app footer **YouTube embed**, and logs `YouTube page finished layer=2 hardware=true` followed by `YouTube layer re-applied=2`. No crash or ANR appeared in logcat. | [Before, 2.82 spinner](honor-x7/13-siam-thai-direct-spinner-2.82.png), [after, 2.83 YouTube video](honor-x7/13-siam-thai-youtube-2.83.png), [playback log](honor-x7/playback-log-2.83.txt) |
| Persistence and cleanup | **Passed.** The YouTube filter selection survived the 2.82 → 2.83 update and relaunch and still showed **YouTube channels · 28 channels**. After testing, the badge was tapped off: it showed `checked=false`, the heading returned to **All channels**, the count to **• 190 channels**, the search stayed blank, and the guide returned to **Page 1 of 2**. No channels were added, deleted or saved during this test; the existing 2.74 data and the user's YouTube URL for `13 Siam Thai` were left intact. PowerTV 2.83 remains installed. | On-device UI hierarchy dumps and screenshots |

## Finding and fix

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
the X7 guide was returned to **All channels** with the YouTube filter off and
the app was left open there.
