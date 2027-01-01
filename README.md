# PowerTV — native Kotlin app for Android TV and Android devices

PowerTV is a native Kotlin + Jetpack Compose replacement for the old WebView
player. The bundled 44,614-row channel catalogue makes the guide work without a
network, while channel logos stay on `powerplayx.com/PowerTV/` and are fetched
on demand. Channels can be added, edited, favourited and removed on the device,
and every main flow is controllable with a TV remote's D-pad and OK/Back keys.

![PowerTV guide on a 1080p Android TV profile](docs/screenshots/guide-tv.png)

More screenshots: [Add channel](docs/screenshots/add-channel-tv.png) ·
[Playback error state](docs/screenshots/player-error-tv.png)

Real-device test: [Xiaomi Pad 5 (Mi 5 tablet), Android 13](docs/testing/mi5-device-test.md)
— [final guide](docs/testing/mi5/final-guide.png) ·
[exit confirmation](docs/testing/mi5/exit-confirm-2.69.png) ·
[first-letter filter](docs/testing/mi5/first-letter-filter-2.70.png) ·
[first-letter dialog](docs/testing/mi5/first-letter-dialog-2.70.png) ·
[phone landscape with first-letter filter](docs/testing/mi5/phone-landscape-first-letter-2.70.png) ·
[USA pagination — page 1](docs/testing/mi5/usa-pagination-2.71.png) ·
[USA pagination — page 2](docs/testing/mi5/usa-pagination-page2-2.71.png) ·
[phone landscape pager](docs/testing/mi5/pagination-phone-2.71.png) ·
[CH7on reconnecting silently](docs/testing/mi5/ch7on-reconnecting-2.72.png) ·
[CH7on after silent reconnect](docs/testing/mi5/ch7on-reconnected-2.72.png) ·
[CH7on real error after retries](docs/testing/mi5/ch7on-error-after-retries-2.72.png) ·
[fixed splash screen](docs/testing/mi5/splash-fixed-2.73.png) ·
[splash crop before the fix](docs/testing/mi5/splash-cropped-before-2.73.png) ·
[category dropdown](docs/testing/mi5/category-dropdown-2.66.png) ·
[phone landscape guide](docs/testing/mi5/phone-landscape-guide-2.66.png) ·
[icon-only TV / Radio / Favorite filters](docs/testing/mi5/guide-icon-filters-2.66.png) ·
[TV icon selected](docs/testing/mi5/icon-filter-selected-2.66.png) ·
[capture toolbar button](docs/testing/mi5/player-capture-toolbar-2.67.png) ·
[capture confirmation](docs/testing/mi5/capture-confirm-2.67.png) ·
[captured channel image](docs/testing/mi5/captured-channel-image-2.67.png) ·
[recording red-dot indicator](docs/testing/mi5/record-indicator-2.68.png) ·
[restored search](docs/testing/mi5/restored-search-2.61.png) ·
[autoplay last channel](docs/testing/mi5/autoplay-last-channel-2.61.png) ·
[restored last play config](docs/testing/mi5/restored-last-play-config-2.64.png) ·
[player toolbar (3 icon buttons)](docs/testing/mi5/player-controls-2.59.png) ·
[muted toolbar](docs/testing/mi5/player-muted-2.55.png) ·
[Radio filter](docs/testing/mi5/filter-radio-2.56.png) ·
[real waveform — cyan](docs/testing/mi5/audio-wave-2.63.png) ·
[real EQ — amber/gold](docs/testing/mi5/audio-eq-2.63.png) ·
[visualization off](docs/testing/mi5/audio-none-2.58.png) ·
[audio access needed](docs/testing/mi5/audio-access-needed-2.58.png) ·
[quick favourite active](docs/testing/mi5/player-favorite-quick-2.53.png) ·
[channel options with Close buttons](docs/testing/mi5/channel-menu-close-2.54.png).

## What is included

| | |
|---|---|
| Package | `com.powerplayx.powertv` (same app identity as the old WebView app) |
| Version | `3.01` (versionCode `301`); versionName = `2.5 + build / 100` |
| Source | <https://github.com/powerplayx/PowerTV-kotlin> |
| Release | <https://github.com/powerplayx/PowerTV-kotlin/releases/tag/v3.01> |
| Website source | [website/](website/) — powerplayx.com pages, assets and README |
| Min / target SDK | 23 / 35 (Android 6.0 through Android 15) |
| UI | Jetpack Compose, Material 3, adaptive phone/tablet/TV grid |
| Playback | Media3 ExoPlayer 1.5.1 with HLS; WebView YouTube embed fallback |
| Images | Coil 2.7.0, server URLs only — no channel artwork in the APK |
| Catalogue | 44,614 channels, 20 categories, 233 countries in bundled SQLite |
| Installable build | [dist/PowerTV-kotlin-3.01.apk](dist/PowerTV-kotlin-3.01.apk) (18.8 MB) |

### Features

- Fast, paged channel guide with live counts, A–Z / Z–A sort, a searchable
  category-only dropdown, separate icon-only TV / Radio / YouTube / Favorite
  toggles in that order, country picker, first-character filter and search.
- **Sync Channels (2.94):** the guide header has a **Sync Channels** action that
  downloads `https://powerplayx.com/PowerTV/powertv-channels.sqlite`, validates
  it as a SQLite channel catalogue, and atomically replaces the working copy on
  the device. Favorites and locally added channels are kept; edited server
  rows and deleted server channels are refreshed from the downloaded catalogue.
- **Cleaner player overlay (2.95):** removed the duplicate favorite star from
  the top-right of the player overlay. Favoriting remains available from the
  bottom quick toolbar and the channel ⋮ menu.
- **Larger launcher shortcut icon (2.96):** the adaptive launcher foreground
  was enlarged from a 54 dp to a 64.5 dp TV/play mark (about 90% of the
  visible 72 dp adaptive mask, still fully inside the circular crop). The
  legacy and TV banner artwork are unchanged.
  [Circle-mask preview](docs/screenshots/launcher-icon-2.96-circle.png).
- **Radio visualizer D-pad control (2.97):** on an audio-only/radio player,
  D-pad **Up** selects the previous visualizer mode and **Down** selects the
  next one (Wave ↔ EQ ↔ None). Left/Right reveal and focus the bottom
  controls, and tapping the stage still cycles forward.
- **Player focus defaults and YouTube D-pad handoff (2.98):** a direct
  TV/video channel opens with the bottom-toolbar **Select channel** button
  focused, while radio keeps focus on its stage. A radio player with no saved
  mode starts at **None**, with no Wave/EQ drawing, no **AUDIO ACCESS NEEDED**
  state and no permission prompt until Wave or EQ is selected. In YouTube
  playback, D-pad **Down** opens PowerTV's bottom toolbar and D-pad **Up**
  closes it and restores native focus to YouTube's own controls; Up no longer
  wakes the PowerTV overlay again.
- **Direct-player toolbar auto-hide (2.99):** direct playback now hides the
  toolbar and footer after the normal 5.5 s idle timeout even when
  **Select channel** (or another toolbar button) has focus. Auto-hide returns
  focus to the video surface or radio stage; revealing controls with D-pad
  Down/Up starts a new timer, and moving between buttons restarts it. Paused or
  buffering playback still keeps controls visible.
- **Playback-preserving channel guide (3.00):** **Select channel** now opens
  the channel guide as a translucent overlay over the still-playing player.
  The current video or radio stage remains visible and keeps playing behind
  the guide; the current channel is focused and scrolled into view. Choosing a
  channel switches playback, while BACK dismisses the overlay and returns to
  the same player. BACK from the player itself still closes playback. Player
  controls stay hidden while the guide or editor has input, and the player
  remains active behind the channel editor.
- **Select-channel overlay tiles (3.01):** the overlay guide now matches
  powerplayx.com/PowerTV: loaded channel logos sit on an opaque white image
  tile (pure white on the focused card), while the rest of each card is
  translucent so the still-playing video shows through. Channels without a
  logo show a transparent-background TV glyph on the translucent tile instead
  of the old dark placeholder box. The main guide screen's cards are unchanged.
- **True pagination — 100 channels per page:** only the current 100-row page
  is loaded and shown. Scrolling to the bottom does **not** append more rows;
  a pager below the grid shows **Page X of N • 100 channels per page** with
  Previous/Next page arrow buttons. Next replaces the page with the next 100
  channels; Previous returns. Changing search/filter/sort resets to page 1.
- **Phone-friendly guide chrome:** on phone landscape (and narrow/short
  windows) the header collapses to logo + compact Search + Add, with one slim
  row of icon-only TV / Radio / YouTube / Favorite toggles followed by Category, Country
  and Sort dropdowns. Channel cards are visible immediately without scrolling
  the filters away; category/type are no longer full horizontal chip strips.
- Channel playback for HTTP(S) HLS and other ExoPlayer-supported streams, with
  automatic fallback through alternate `stream_urls`, generic URLs forced to
  HLS as a second attempt, and clear offline/geo-restriction errors.
- **Silent reconnection:** transient direct-stream failures (network drop,
  timeout, HTTP error, live-window/playlist errors, or a live stream ending)
  are retried invisibly before an error panel is shown. ExoPlayer alternates
  through the channel's stream URLs first, then recreates and re-prepares the
  stream with delays **1 s → 2 s → 4 s → 8 s → 15 s → 30 s** (~60 s total).
  The player stays on screen with only its normal buffering indicator; the
  error panel appears only after every attempt fails. A stream that plays
  normally for 3 seconds gets a fresh retry budget, so later drops reconnect
  again. Permanent format/decoder errors and non-live ended streams still
  show their real error immediately.
- **Uncropped Android 12+ splash:** the splash uses a dedicated safe-zone
  `splash_icon` instead of the full launcher bitmap. The PowerTV badge and
  wordmark are centred inside Android 12's visible circle, with transparent
  corners for OEMs that use a square mask. The launcher icon itself is
  unchanged. Generated by `tools/generate_assets.py`.
- **Guide footer (2.88):** removed the **Try PowerPOS — sign up by email**
  button below the guide pager. The pager is now the last row of the guide
  footer in both compact and roomy layouts. The separate powerplayx.com
  PowerPOS website and its homepage card are unchanged.
- Embedded YouTube fallback for the 4,329 YouTube-only rows (and for YouTube
  watch/embed URLs entered in the editor).
- **YouTube clips and playlists as stream URLs:** the editor's Stream URL
  accepts a YouTube Clip link (`youtube.com/clip/…`). The app reads the clip
  page, extracts the original video ID plus start/end times, and plays that
  range in the privacy-enhanced YouTube embed. Playlist links
  (`youtube.com/playlist?list=…`, `embed/videoseries?list=…`, or a watch URL
  with `list=…`) become playlist embeds (`/embed/videoseries?list=…`), or a
  video embed carrying `list=…` so playback can continue through the list.
  Shorts, live, youtu.be and `music.youtube.com` links work in the Stream URL
  field too; the editor help text was updated to mention Clips and playlists.
- **YouTube video visible (2.80):** 2.75 played YouTube audio but did not
  paint the video surface on the HONOR WebView; the 2.76–2.79 fix attempts
  then measured the iframe at 0 px tall because this WebView resolved the
  wrapper's `html`/`body`/`vh` height rules to zero. The iframe is now sized
  explicitly from `window.innerWidth` / `innerHeight` in device pixels: 16:9
  centred in portrait and full height in landscape. The WebView is kept on
  `View.LAYER_TYPE_HARDWARE` (factory,
  `AndroidView.update` and after `onPageFinished`), grants protected-media
  permission through `WebChromeClient`, and the app explicitly enables
  hardware acceleration. On the Honor Magic 7 Pro the Clip now shows the
  actual video frame with controls (`0:03 / 4:18`); the playlist shows its
  video artwork.
- **Automatic YouTube channel thumbnail (2.81):** when a channel has no
  explicit logo, a YouTube video, Shorts, live, Clip or playlist stream URL
  supplies the channel image. Plain video links resolve immediately to
  `https://i.ytimg.com/vi/<videoId>/hqdefault.jpg`; Clip links reuse the
  resolved original video ID; playlist links use YouTube oEmbed's thumbnail
  (cached). This works for URLs already saved before 2.81 too. Explicit
  logos/captured screenshots still take priority. Guide cards, player header
  and audio-only stage all use the thumbnail; guide cards crop it to fill the
  card image area. Editor help text mentions the fallback.
- **YouTube icon filter (2.82):** the guide's filter row has an icon-only
  YouTube badge after TV / Radio and before Favorite. It is red when selected and
  filters to YouTube-primary channels: a channel whose editable URL or
  `stream_urls` is a YouTube link, or an imported `youtube_urls` entry when no
  direct URL is set. On the seed catalogue this is **4,329 channels**
  (`youtube.com`, `youtube-nocookie.com` and `youtu.be` links). It combines
  with search, TV/Radio, favorites, category, letter and country filters; the
  heading reads **YouTube channels** or e.g. `News · YouTube`, and the choice
  is saved in `filter_youtube_only`. A direct editable URL still takes
  priority over its YouTube fallback; a YouTube editable URL wins over stale
  hidden direct fallbacks (2.83). YouTube Mix (`RD…`) playlists
  now also get a thumbnail: when oEmbed returns 404, the resolver fetches the
  playlist page with `&playnext=1`, uses the first `videoId` and loads its
  `hqdefault.jpg`.
- **Primary URL wins during playback (2.83):** when the editable URL is a
  YouTube video, Shorts, live, embed, playlist or Clip link, stale imported
  `stream_urls` no longer switch the player into direct ExoPlayer mode. This
  fixes a seed channel edited to YouTube that could spin indefinitely on its
  old HLS fallback. Changing the editable URL also clears the old hidden
  `stream_urls` / `youtube_urls` fallbacks; name- or logo-only edits keep them.
- **Unified player toolbar (2.89):** direct and YouTube playback use the same
  bottom icon row: accent **Select channel**, **Favorite**, **Mute**, **Capture
  TV screen**, and **Record TV screen**. The YouTube mute button sends
  mute/unMute commands to the embedded player and shares the saved mute state
  with direct playback. The former top-left and left-middle back arrows are
  removed; **Select channel** now opens the guide overlay while playback
  continues. Selecting a channel switches playback, and BACK in the overlay
  returns to the same player; BACK from the player leaves playback and returns
  to the guide. Search/filter state is preserved. The error panel's centered
  **Back to guide** button remains.
- **Android TV remote toolbar (2.89; D-pad entry in 2.91, two-way handoff in
  2.98):** while YouTube playback owns the on-screen focus, D-pad **Down** (or
  MENU/INFO) opens the PowerTV toolbar with a selection ring starting on
  **Select channel**. D-pad Left/Right moves the ring across the five icons, OK
  activates the selected icon, D-pad Up closes the app toolbar and returns
  native focus plus the Up key to the embedded YouTube controls, and BACK
  closes the ring. When the app toolbar is closed, other D-pad keys go straight
  to YouTube and do not wake the overlay. YouTube's own controls remain
  available outside this app-toolbar mode.
- **Adaptive launcher icon (2.90):** Android 8+ launchers now use a proper
  adaptive icon with a full-bleed dark background and a larger TV/play
  foreground, instead of a legacy square bitmap that launchers shrink. Legacy
  mipmap icons are supplied for Android 6–7, and the splash icon is unchanged.
- **Automatic GitHub updates (2.92):** release builds check the latest PowerTV
  GitHub release once at startup. If a newer version exists, a remote-friendly
  dialog shows the version, download size and release notes. **Update now**
  downloads the APK to private app storage, verifies its SHA-256 and opens
  Android's package installer. **Later** dismisses the prompt for that run.
  Installing 3.00 once is the manual step from 2.91; 2.92 and later already
  check for future releases themselves.
- **Guide version label (2.93):** the channel-selection guide shows the running
  version under the PowerTV logo (`v2.93`), in both the compact/phone header
  and the roomy TV/tablet header. The label comes from `BuildConfig.VERSION_NAME`
  and updates automatically with each release.
- **Auto-hide with mouse and touch wake-up (2.85):** the toolbar and footer
  share one auto-hide timer (5.5 s direct, 6.5 s YouTube). Moving or hovering a mouse, touching or dragging the video or the
  YouTube WebView, or mouse-wheel / generic motion brings the full control set
  back and restarts the timer. Activity resets are throttled to 250 ms.
  Direct-player taps still toggle the toolbar when no other control was used;
  WebView input observers never consume events, so YouTube's own on-screen
  controls keep working. Player-handled hardware keys (for example YouTube
  D-pad Down, MENU/INFO, media keys and direct-mode D-pad) also wake the
  controls, while keys consumed by the YouTube WebView stay under YouTube's
  control.
- On-device channel management: **Add channel** from the header, and **⋮ →
  Edit channel / Delete channel / Add or remove favourite** on each card.
  Includes validation, category/country pickers, a discard-changes guard and a
  delete confirmation.
- The channel options popup has a visible **X** in the top-right corner and a
  wide **Close** button at the bottom, so you can dismiss it by tapping either
  one without knowing the BACK gesture or button.
- Persistent favourites stored in a local `favorites` table.
- Quick favourite star in the player's bottom icon toolbar; it fills gold
  immediately when the current channel is favourited, without leaving playback.
- Mute toggle icon in the player's bottom toolbar: VolumeUp / VolumeOff with an
  accent tint while muted for ExoPlayer streams.
- **Separate filter controls:** Category (dropdown) is independent from
  **Favorites**, which is a standalone star icon toggle. **TV**, **Radio** and
  **Favorite** use icon-only buttons — no text or count labels — and combine
  with search, category and country.
- **First-character filter:** the **All letters** dropdown filters channel
  names by their first character — choose any letter **A–Z**, or **#** for
  names starting with a number, symbol or non-Latin character. It combines
  with search, category, country, TV/Radio and Favorite, and is saved with
  the rest of the guide view for the next start.
- **Real audio visualizer:** radio stations default to **None** and can show a
  real **Wave** or 28-band **EQ** from the actual ExoPlayer output. Tap the
  stage or use D-pad **Up/Down** to cycle **Wave → EQ → None**. Wave uses a
  cyan/mint palette; EQ uses amber/gold.
  No microphone recording is stored or sent.
- **Guide focus restoration:** opening the guide overlay with Select channel,
  or leaving the player with BACK, focuses and scrolls to the channel that was
  just playing, not the top of the guide.
- **Capture TV screen as channel image:** the player bottom toolbar now has a
  camera icon. It captures the live TV picture without the controls, then
  previews it and asks **Use captured screen as channel image?** before
  replacing the channel image. **Use as image** saves the JPEG locally and
  updates the guide card, player header and radio stage; **Keep current**
  leaves the existing image untouched. Captures survive restarts and are never
  uploaded.
- **Record channels to MP4:** the player bottom toolbar has an icon-only
  **Record TV screen** button (filled red dot). After Android's screen-capture
  consent prompt it records the video and app audio. **2.87 adds the audio
  permission gate and full-display capture:**
  - **Permission first:** if `RECORD_AUDIO` is not granted, tapping Record asks
    for it before opening the screen-capture prompt. Denying it shows
    **Microphone permission is required to record sound. PowerTV did not start
    a silent recording.** and does not start a recording. The permission is
    used for `AudioPlaybackCapture`, not to record the microphone.
  - **Full display on Android 14+:** the capture request uses
    `MediaProjectionConfig.createConfigForDefaultDisplay()`. On the Honor
    Magic 7 Pro (Android 17) the system prompt preselected **Entire screen** and
    disabled **A single app** for PowerTV; on the HONOR X7 (Android 15) it
    preselected **Entire screen** in the capture dialog.
  - **No silent clips:** the recorder fails with a clear message and removes
    the partial file if audio capture cannot initialize after permission,
    instead of silently saving a video-only MP4.
  - **Indicating state:** a red dot blinks in the top-right corner for the
    whole recording. Tapping the record button (now a stop icon) or pressing
    **BACK** stops recording and keeps the player open; another BACK leaves
    the player normally.
  - **Output:** H.264 MP4 (up to 1280 px wide, 30 fps, about 5 Mbps) with an
    AAC stereo 44.1 kHz audio track (the same permission the radio visualizer
    uses).
  - **Location:** saved through MediaStore as
    `DCIM/PowerTV/PowerTV_<channel>_<date>_<time>.mp4` (for example
    `PowerTV_BBC_20261227_130932.mp4`). Clips are real MP4 files with correct
    video/audio durations, ready for the gallery or any player.
  - Recording runs in a foreground service with a low-priority notification;
    leaving the player or backgrounding the app also stops recording and
    finalizes the file. Requires Android 10 or newer (older versions show a
    message and leave normal playback available).
- **Confirm before exit:** pressing BACK on the guide opens **Exit PowerTV?**
  with **Cancel** and **Exit**. Cancel, BACK or tapping outside closes the
  dialog and keeps the guide open; Exit closes the app. The dialog also notes
  that favorites, search, and the last played channel are saved. The player's
  own BACK behavior (stop recording first if recording, otherwise return to
  the guide) and the editor's discard-changes guard are unchanged.
- **Startup resume (local device):** the search query and the rest of the guide
  view (filters and sort) are saved and restored on the next cold start,
  showing the same result channels. The last played channel opens
  automatically once per start. Mute state and Wave/EQ/None visualizer mode
  are also remembered as the last player configuration.
- **Startup location filter:** when there are no favourite channels, the app
  asks once for approximate location, detects the country, and starts with the
  matching country filter. If favourites exist, location is not used.
- Android TV launcher entry with a 320×180dp banner, touchscreen not required,
  immersive full-screen playback, screen-on while the app is open.
- Remote-first focus rings and key handling for D-pad, OK/Enter, Back,
  Media Play/Pause and Channel +/−.
- Phone/tablet layouts: two-column grid and stacked editor fields on narrow
  screens; safe-area padding for notches and gesture bars.

## Install the built APK

Copy [dist/PowerTV-kotlin-3.01.apk](dist/PowerTV-kotlin-3.01.apk) to an
Android TV, phone or tablet and open it, or sideload with:

```bash
adb install -r dist/PowerTV-kotlin-3.01.apk
```

GitHub release: [PowerTV Kotlin 3.01](https://github.com/powerplayx/PowerTV-kotlin/releases/tag/v3.01)
— APK and `.sha256` sidecar attached.

The APK is signed with the Android **debug** key so it can be sideloaded. This
is also the signing key used by the in-app updater; an update built with a
different key will be rejected by Android. If
the old WebView app on a device was signed with a different release key,
Android will reject the in-place upgrade; uninstall the old app first (this
also removes its WebView-local favourites). Replace the signing config in
[app/build.gradle.kts](app/build.gradle.kts) before any Play Store or
production-key distribution.

## Build from source

Requirements:

- JDK 17+
- Android SDK Platform 35 and Build Tools 35+ (36.0.0 was used for the shipped
  APK); point `ANDROID_HOME` at the SDK or add `sdk.dir` to `local.properties`
- Internet access on the first build for Maven dependencies

```powershell
# Windows PowerShell
$env:JAVA_HOME = "C:\path\to\jdk17"
.\gradlew.bat testDebugUnitTest assembleRelease
```

```bash
# macOS / Linux
./gradlew testDebugUnitTest assembleRelease
```

The release APK is written to
`app/build/outputs/apk/release/app-release.apk`. Copy it to `dist/` and rename
it to `PowerTV-kotlin-<versionName>.apk` when publishing a new build.
The Gradle wrapper is pinned to Gradle 8.11.1; Android Gradle Plugin 8.7.3,
Kotlin 2.0.21 and Compose BOM 2024.12.01 are used.

### Version and build number

The release version follows the requested rule:

```text
versionName = 2.5 + build / 100     (build 0 = 2.50, build 1 = 2.51, build 2 = 2.52)
versionCode = 250 + build           (versionCode 250, 251, 252 …)
```

`build-number.txt` holds the current build number (currently `51`). Override it
for a one-off build with `-PbuildNumber=N` or the `BUILD_NUMBER` environment
variable:

```powershell
.\gradlew.bat -PbuildNumber=50 assembleRelease
```

Increment `build-number.txt` for each new release. The current GitHub release
is `v3.01` (build 51); subsequent releases use tags such as `v3.02`, `v3.03`, etc.

`AUTO_UPDATE_CHECK` is `false` in debug builds and `true` in release builds.
The startup updater therefore only runs in release APKs; debug builds and the
Robolectric tests stay deterministic.

To regenerate the launcher icons, banner and splash icon after changing
[tools/generate_assets.py](tools/generate_assets.py):

```bash
python tools/generate_assets.py
```

## Startup location country filter

Run only at app start, once per process:

1. If the `favorites` table has any rows, the app does **not** use location and
   opens with its normal unfiltered guide.
2. If there are no favourites and location services/providers are available:
   - With `ACCESS_COARSE_LOCATION` already granted, the app reads the latest
     network/fused location (requesting a fresh fix for up to 6 s when the last
     fix is older than 15 minutes), then reverse-geocodes it with Android's
     `Geocoder`.
   - Otherwise it asks for approximate location **once**. The one-time prompt
     flag is stored in app preferences, so declining does not cause repeated
     prompts. Granting the permission later in Android Settings works on the
     next start.
3. The geocoder's ISO country code is matched to the catalogue. Android's `GB`
   maps to the catalogue's `UK` entry when present. Unknown codes, a missing
   geocoder, disabled location services or a denial simply leave the guide on
   **All countries**.
4. When a country matches, the country filter is applied and a message shows
   “Showing channels for &lt;country&gt; — detected from your location”. The
   auto-filter is skipped if the user already chose a filter, manually opened
   a channel/editor during the lookup, or added a favourite. The channel
   reopened automatically by startup resume is not treated as a manual choice.

Only `ACCESS_COARSE_LOCATION` is declared. Coordinates are processed locally
and are never sent to the PowerTV server; Android's geocoder is a system
service. The guide remains fully usable if permission is denied.

If a non-default guide filter was restored from the previous session (search,
category, first character, country, TV/Radio type or favourites-only), startup
location is skipped so it cannot replace those restored results. A saved sort order alone
does not block location detection. Clearing the filters saves the default view,
so location detection runs again on the next start.

## Startup resume: search and last played channel

The guide view is stored in app preferences `power_tv_state` whenever it changes:

- **Search query** — restored before the first page query, shown in the search
  bar (`Search: “…”`) and in the search dialog, with the same filtered result
  channels and live counts.
- **The rest of the view** — category, first character, country, TV/Radio
  type, Favorites-only toggle and A–Z / Z–A sort are saved too, so the next
  start shows the same channels in the same order. Changing filters or using
  Clear filters updates the saved view.
- **Last played channel** — saved when a channel opens and when CH+/CH− zaps to
  a neighbour. On the next cold start the app automatically opens that channel
  once (for example, BBC after a BBC search). If the saved channel was deleted
  or no longer exists, it is forgotten and the guide opens normally.

The startup order is: restore the saved view → load the guide page → start
location detection if the view is default and there are no favourites, and
reopen the saved last-played channel once. Select channel opens the guide
overlay while the restored channel keeps playing; BACK in the overlay returns
to the player, while BACK from the player leaves playback and returns to the
restored guide. A fresh install, Clear filters, or delete/reinstall resets
the saved search; playback always starts from the channel's live stream rather
than a saved position.

## Local device storage

Everything is kept on the device only — there is no account, cloud sync or
server-side preference:

- **Favorites:** stored in the app's local SQLite `favorites` table. They
  survive closing the app, force-stop and app updates; clearing app data or
  uninstalling removes them.
- **Search results and guide view:** search text, category, first character,
  country, TV/Radio type, Favorites-only and sort are stored in the local
  `power_tv_state` SharedPreferences. Search runs against the bundled local
  SQLite catalogue, so restoring the view returns the same result channels
  without a network request.
- **Last play configuration:** the last played/zapped channel id is in
  `power_tv_state`; the player opens it once on the next cold start. The
  player's **mute** state and **Wave / EQ / None** visualizer mode are stored
  in `power_tv_player`, so reopening the player or restarting the app keeps the
  same audio and visual configuration.
- **Captured channel images:** a confirmed player-screen capture is saved as
  a JPEG under the app-private `files/local-captures/` directory, and that
  channel's `logo` field points to `local-captures/<file>.jpg`. The image is
  read only from the local device and never uploaded. Clearing app data or
  uninstalling removes captures too. Screen capture requires Android 8.0+.
- **Recorded TV clips:** saved through MediaStore in the shared
  `DCIM/PowerTV/` folder as MP4 files. They remain in the gallery after
  clearing app data; delete them from the gallery/file manager (or the
  `DCIM/PowerTV` folder) to remove them. Recording requires Android 10+.
- **Downloaded updates:** APK downloads live in the app-private
  `files/updates/` folder and are removed on cancel, dismissal or checksum
  failure. They are not channel or preference data.

## TV / Radio / YouTube / Favorite filters

**TV**, **Radio**, **YouTube** and **Favorite** are separate **icon-only**
toggle buttons in that order (TV icon, radio icon, YouTube badge, star). They
show no text or count labels; their accessibility names are “TV channels”,
“Radio channels”, “YouTube channels” and “Favorite channels”.

- **TV** and **Radio** are mutually exclusive type toggles. Tapping the active
  one again turns it off, meaning all types; there is no explicit All types
  chip.
- **YouTube** filters to the YouTube-primary channels described above. It is
  red when selected and combines with the other filters and search.
- **Favorite** is a standalone favorites-only toggle, separate from Category.
  It combines with TV/Radio/YouTube, category, country and search.
- Category is chosen from the searchable **All categories** dropdown. It lists
  only All categories and every category with live counts — Favorites is not
  a category option.

- **Radio** matches explicit radio metadata: `famelack_kind = 'radio'`
  (26,585 Framelack stations) or the manual `cat = 'radio'` category
  (14 stations). That is **26,599 radio** channels in the bundled catalogue.
- **TV** is the complement: every non-radio channel, including webcam-style
  video feeds that are not tagged as radio. That is **18,015 TV** channels.
- The selected type, YouTube and Favorite toggles are kept while sorting,
  searching, zapping and opening a channel; **Clear filters** resets them.

## Audio-only visualizer

When a channel is audio-only (the same rows used by the **Radio** type:
`famelack_kind = 'radio'` or `cat = 'radio'`) and ExoPlayer is its playback
engine, the player replaces the empty video surface with a real audio stage:

- station logo and name, plus **AUDIO ONLY · LIVE RADIO** (or **TUNING IN…**
  while buffering);
- **Wave** — a 512-sample oscilloscope waveform captured from the live
  ExoPlayer audio session;
- **EQ** — 28 log-spaced frequency bands computed from the real FFT, with
  per-frame auto-gain, smoothing and a reflection;
- **None** — the default for a radio player with no saved choice; hides the
  Wave/EQ drawing and leaves the station stage/dark background. The current
  mode is always shown under the status.

**Colours:** **Wave** is cyan/mint — its trace, label, glow and logo ring are
cool-toned. **EQ** switches the whole stage to a warm **amber/gold** palette —
the 28 bars use a cream → gold → amber gradient, the reflection is amber, the
glow is orange/gold and the status, mode label and logo ring are gold. The
mode is therefore distinguishable by colour as well as by shape.

Tap the stage (or its label) to cycle **Wave → EQ → None → Wave**, or on a
TV remote use D-pad **Up** (previous) / **Down** (next); both reveal the
controls. In radio mode D-pad **Left/Right** reveals and focuses the bottom
toolbar so the existing Up/Down visualizer shortcut does not block
Select channel, Favourite, Mute, Capture or Record. The chosen mode is kept
while zapping and restored after a restart. The same bottom toolbar (Select channel, Favourite, Mute)
works as usual.

**Permission:** Android's `Visualizer` API requires `RECORD_AUDIO`. Screen
recording requests the same permission before starting `AudioPlaybackCapture`;
that is separate from the exo-player session. Radio opens with **None** and
does not show **AUDIO ACCESS NEEDED** or request permission by itself.
Selecting **Wave** or **EQ** without access (tap or D-pad Up/Down) shows the
system prompt; after allowing, the selected mode starts and is remembered.
Denying leaves the stage at **None**, and the next selection asks again. The
permission is used only to read
waveform levels and FFT magnitudes from this app's own ExoPlayer session — no
microphone audio is recorded, stored or uploaded. Returning to the app from
Settings also picks up a newly granted permission. The manifest declares
`android.hardware.microphone` as `required="false"`, so Android TV boxes without
a microphone remain supported.

Video channels keep the normal `PlayerView`; YouTube-embedded stations keep
their embedded controls. No visualizer permission is requested for video
channels; only starting a screen recording asks for audio-capture permission.

## Remote and touch controls

| Screen | Remote / D-pad | Action |
|---|---|---|
| Guide | D-pad arrows | Move the focus ring between the header, Search, the TV / Radio / YouTube / Favorite icon toggles, Category / First letter / Country / Sort dropdowns, channel cards and each card's **⋮** button |
| Guide | First-letter dropdown | Filter by the first character of the channel name: **All letters**, **A–Z**, or **#** for names starting with digits/symbols/non-Latin characters |
| Guide | Pager (below the grid) | **Previous page** / **Next page** arrows replace the current 100-row page; the label reads Page X of N • 100 channels per page. Filters/search changes reset to page 1; scrolling never auto-loads more rows |
| Guide | BACK | Normal guide: show **Exit PowerTV?** — Cancel/BACK stays in the guide; Exit closes the app. When the guide is the player overlay: close the overlay and return to the still-playing channel |
| Guide | OK / Enter | Open the focused control: play a channel, choose a filter, or open the options menu |
| Guide | OK on search bar | Open the Search dialog and keyboard. Type a name; the guide filters after a 280 ms debounce. Keyboard Search/Done or **Done** applies; **Clear** resets the query. BACK hides the keyboard, then closes the dialog |
| Guide | **⋮** on a card | **Edit channel**, **Add/Remove favourite**, or **Delete channel**; the popup has a top-right **X** and a bottom **Close** button to dismiss it without BACK |
| Guide | TV / Radio / YouTube / Favorite icons | Tap **TV** or **Radio** to filter the type; tap the active icon again for all types. Tap the YouTube badge for YouTube-primary channels and the star for favorites only; both combine with the other filters and search |
| Player | D-pad **Down** | Direct playback: move focus to the icon-only Select channel / Favourite / Mute / Capture / Record buttons, or reveal them when hidden. TV/video channels open with Select channel focused. Audio-only/Radio: selects the next visualizer mode (Up selects the previous mode); Left/Right focuses the bottom controls. YouTube playback: open PowerTV's toolbar with the selection ring on Select channel, with no MENU/INFO press required |
| Player | D-pad **Up** | YouTube playback: close PowerTV's toolbar and return native focus plus the Up key to the embedded YouTube controls. When YouTube already owns focus, Up stays in YouTube and does not reopen the PowerTV overlay |
| Player | OK / Enter when the video is focused | Open the translucent guide overlay while playback continues (same as the center Select channel icon button), with the just-played channel focused and scrolled into view |
| Player | Star icon in the bottom toolbar | Toggle the current channel's favourite immediately; the star fills gold while it is a favourite |
| Player | Volume icon in the bottom toolbar | Mute or unmute direct ExoPlayer or embedded YouTube playback; the icon switches between VolumeUp and VolumeOff and is accent-tinted while muted |
| Player | Camera icon in the bottom toolbar | Capture the current TV picture without the controls, preview it and ask **Use captured screen as channel image?** before changing the channel image. **Use as image** saves locally; **Keep current** cancels |
| Player | Record icon in the bottom toolbar | Request microphone permission if needed, then start recording after Android's screen-capture consent prompt; while recording the icon becomes Stop and a red dot blinks at the top-right. The MP4 is saved to `DCIM/PowerTV` when recording stops |
| Player (touch) | Audio-only / Radio stage | Tap the stage to cycle **Wave → EQ → None → Wave**; shows the current mode label. D-pad Up/Down also cycles modes on a remote. Radio with no saved mode opens at None; selecting Wave/EQ without audio permission opens the Android audio-access prompt |
| Player | Select channel icon | Open the channel guide as a transparent overlay over the still-playing player. The current channel is focused and scrolled into view; choosing another channel switches playback |
| Player | BACK from the video | Close playback and return to the guide on the channel that was playing — the guide scrolls its row into view and (in D-pad/TV mode) focuses that card |
| Player | Media Play/Pause key | Play or pause |
| Player | **CH+ / CH−** | Previous / next channel in the same filtered, sorted guide |
| Player | MENU / INFO | Reveal the controls overlay. On the YouTube player D-pad Down also starts the Android TV toolbar mode with the ring on Select channel. In that mode D-pad Left/Right moves the ring, OK activates the icon, D-pad Up closes the app toolbar and returns focus to YouTube, and BACK closes the ring |
| Player | BACK | In the guide overlay: close the overlay and return to the same playing channel. Otherwise: while recording stop and save the MP4; leave the player, or hide controls first if a control button currently has focus. In YouTube remote-toolbar mode, BACK closes the ring first |
| Editor | D-pad Down / Up | Move through the form, pickers, HD row, Delete and Save |
| Editor | OK on a text field | Show the on-screen keyboard; IME Next/Done moves through fields |
| Editor | OK on Category / Country | Open a searchable picker; D-pad chooses, OK selects, BACK closes |
| Editor | BACK | Closes a picker/dialog first; otherwise leaves the editor and asks before discarding unsaved changes |
| Update dialog | D-pad / OK / BACK | **Update now** is focused by default; Left/Right moves between **Later** and the primary action, OK activates, and BACK or Later closes the prompt. During download, Cancel stops it. **Install now** opens Android's installer, or the app's unknown-sources setting first when permission is needed |
| Any dialog | D-pad / OK / BACK | Move between buttons, activate, or dismiss |

Touch input works everywhere too: tap a channel card to watch, tap the video
while controls are hidden to reveal them, and tap the Back/Favourite/control
buttons directly.

YouTube embed mode uses the embedded player's own controls. From the player
itself, hardware BACK leaves playback and returns to the guide; while the
guide overlay is open, BACK closes the overlay and returns to the still-playing
player. Channel +/− zapping and the custom icon-only
Select channel / Favourite / Mute overlay are available on ExoPlayer channels;
the Previous/Next toolbar buttons were removed in 2.59. There is no pause button.

On a touchscreen tablet in Android touch mode, the system suppresses
programmatic initial focus; the first D-pad key starts focus traversal
(search / filter dropdowns → cards) and the focus ring is shown. On a real
Android TV (non-touch mode), the guide requests focus on the first card on
load, and the player uses a FocusRequester to move focus from the video surface
into its icon-only Select channel / Favourite / Mute controls;
that TV-only path still needs a physical Android TV check.

## Automatic updates from GitHub

Release builds (`AUTO_UPDATE_CHECK=true`) check
`https://api.github.com/repos/powerplayx/PowerTV-kotlin/releases/latest` once
per app process after the catalogue starts. Debug builds skip the check so
local tests and screenshots remain deterministic.

- A release is offered only when its `v<major>.<minor>` tag is newer than the
  installed version and it contains a `PowerTV-kotlin-<version>.apk` asset (or,
  if absent, another `.apk` asset).
- The updater prefers the GitHub asset digest (`sha256:…`) and falls back to
  the `.apk.sha256` sidecar asset. It will not download an update without a
  SHA-256 checksum.
- The update dialog shows the installed and new versions, the download size
  and a short release-notes summary. **Update now** streams the APK into
  private storage with progress, checks the SHA-256, then opens Android's
  package installer through a FileProvider. **Later** dismisses the prompt for
  the current process; a fresh launch checks again.
- On Android 8+ the app requests the per-app **Install unknown apps**
  permission when needed. Android's package installer still asks for
  confirmation before installing. A sideloaded app cannot silently install an
  APK without device-owner or root privileges.
- Updates must be signed with the same key as the installed app. The published
  APKs are debug-signed; a locally built APK with a different key will be
  rejected by Android's signature check. An in-place update preserves app data.
- **2.91 and older do not contain this updater.** Install the latest release
  (currently `3.01`) once manually; it will then find and offer future GitHub
  releases. The first update
  prompt appears on the next app process start after a newer release is
  published.

## Channel database and images

### Bundled seed, writable working copy

- [app/src/main/assets/powertv-channels.sqlite](app/src/main/assets/powertv-channels.sqlite)
  is the bundled seed catalogue: 44,614 rows, 20 categories, 233 countries,
  18,038,784 bytes, SHA-256
  `cd7107be7294a3ef0c7888bb30c8f77003a54c575d5c2206c371ef473cb67118`.
- On first launch the app copies the asset to its private storage as
  `powertv.db`, then creates a `favorites` table. Subsequent launches reuse the
  working copy, so edits survive restarts and app updates. The bundled asset
  itself is never modified.
- Because the working copy is preserved, a future version that ships a newer
  seed database can be handled with **Sync Channels** or by clearing the app's
  storage (Android Settings → Apps → PowerTV → Storage → Clear storage) resets
  all channels and favourites to the bundled seed.
- **Sync Channels (2.94):** the header action downloads
  `https://powerplayx.com/PowerTV/powertv-channels.sqlite` with progress,
  verifies that it is an SQLite catalogue with the required tables/columns and
  a non-empty `channels` table, then validates and atomically swaps the working
  database. Channel favourites and locally added `source='in-app'` rows are
  restored when they still exist; edits to server rows are replaced by the
  downloaded data. A confirmation dialog explains the replacement first.
- Only the seed's core editable fields are written by the editor (`name`,
  `url`, `logo`, category/country fields, language, group, HD). Extra
  provenance/EPG/YouTube columns on existing rows are left intact. A changed
  logo may clear or update `logo_remote`; an unchanged logo keeps it.
- Adding a channel assigns an id like `local-<uuid>` and `source='in-app'`.
  Category and country choices come from the seed's lookup tables; the editor
  does not create new categories or countries.

### Images stay on the server

No channel logos or channel image files are bundled in the APK. The only files
under `assets/` are the SQLite catalogue and Android's generated baseline
profiles. The PNG files in the APK's `res/` are app/library resources (launcher
icon, TV banner, placeholder vector, Material icons), not channel artwork.

For each card the app resolves the logo at runtime:

- `channels/123.png` (653 seed rows) → `https://powerplayx.com/PowerTV/channels/123.png`.
  The 653 relative paths resolve to the server's `/PowerTV/channels/` URLs.
- Absolute `http(s)://…` logo URLs in the seed (7,605 rows) are loaded from
  their original host. The 36,356 rows with no logo use a local placeholder
  vector.
- The editable logo field also accepts an absolute image URL or a
  server-relative path. Relative paths are resolved against
  [LogoUrl.kt](app/src/main/java/com/powerplayx/powertv/util/LogoUrl.kt)'s
  `CATALOG_BASE_URL`. Change that constant if the site's base path moves.
- Coil may cache fetched artwork in memory/disk on the device as a runtime
  cache; the server remains the source and no artwork is compiled into the APK.

## Playback coverage and limitations

The bundled catalogue breaks down as:

| Rows | Behaviour in this app |
|---|---|
| 40,272 with HTTP(S) `url` | ExoPlayer (HLS module + MIME inference), alternate `stream_urls` and forced-HLS retry |
| 4,329 YouTube-only (`url` empty, `youtube_urls` set) | Embedded YouTube WebView fallback |
| 13 legacy non-HTTP rows (12 `rtmp://` and 1 `srt://`) | Shown in the guide; playback shows the error screen because ExoPlayer does not play these protocols natively |

The app allows cleartext HTTP because many public IPTV streams still use it.
Streams are third-party links; a channel can be offline, geo-restricted or
change URL at any time. The error screen explains the likely cause and offers
Back, Retry (when a source exists), CH+/CH− zapping and editing the channel's
URL from the guide. A YouTube embed needs an installed Android System WebView
and an internet connection. The player retries direct candidates
automatically before falling back to YouTube.

## Channel management in the UI

1. Tap **Add channel** in the header (or focus it and press OK).
2. Fill **Channel name** and **Stream URL** (HTTP/HTTPS HLS or stream URL, or a
   YouTube watch/embed URL). **Logo URL or server path** is optional.
3. Pick a category and country; optionally set language, group and the HD
   badge; press **Save**.
4. On any guide card, focus/open the **⋮** button and choose **Edit channel**.
   The editor can also change the favourite flag via the **⋮** menu.
5. **Delete channel** is available in the editor and in the **⋮** menu; both
   ask for confirmation. Deleting also removes the channel's favourite row.

Validation rules:

- Name is required and capped at 120 characters.
- A new channel requires an `http://` or `https://` URL. An existing seed row
  may keep a legacy non-HTTP/empty URL unchanged so metadata-only edits work;
  clearing it or changing it to a non-HTTP URL is rejected.
- A logo is optional; if present it must be an HTTP(S) URL or a safe
  server-relative path (for example `channels/123.png`).

All edits are local to the device. Management does not write back to the
bundled SQLite seed, the server or other devices.

## Project layout

```text
app/src/main/
  assets/powertv-channels.sqlite          bundled 44,614-row seed
  java/com/powerplayx/powertv/
    MainActivity.kt                      immersive full-screen host
    data/                                SQLite seed copy, paged queries, CRUD, favourites
    playback/PlaybackResolver.kt         pure direct/YouTube fallback planning
    ui/MainViewModel.kt                  StateFlow UI state + coroutines on Dispatchers.IO
    ui/PowerTvRoot.kt                    loading/error, screen switch, messages
    ui/screens/                          HomeScreen, PlayerScreen, ChannelEditorScreen
    ui/components/                       focusable buttons/chips/cards, pickers, dialogs
    ui/theme/PowerTvTheme.kt             dark palette and typography
    util/                                logo URL resolver, field validation
  res/                                   app icon, TV banner, placeholder, manifest theme
app/src/test/                            JUnit + Robolectric tests
tools/                                   asset generator, catalogue verifier
docs/screenshots/                        Robolectric renders of the 1080p TV layout
dist/                                    APK release artifacts
```

The guide never loads all 44,614 rows into memory at once. `ChannelRepository`
loads 100-row pages with `LIMIT/OFFSET`, computes facet counts in SQL, and finds
neighbours for CH+/CH− with a keyset boundary in the current filter and sort.
The UI moves query work to `Dispatchers.IO`.

## Verification and tests

Run all JVM tests:

```powershell
.\gradlew.bat testDebugUnitTest
```

The suite has 66 tests:

- 51 pure JVM tests for logo URL resolution (including local-capture paths),
  field validation, country
  code mapping, playback fallback planning and primary-source precedence,
  silent-retry classification/backoff, filter/sort SQL generation,
  the TV/Radio split predicates, YouTube URL predicates and Mix playlist page
  thumbnail parsing, the real waveform/FFT-to-bar conversions, radio's
  None visualizer default, the TV player's Select-channel initial focus policy,
  the direct toolbar's playing-only auto-hide timer, and updater version
  comparison and download-size formatting.
- `ChannelRepositoryTest` (Robolectric, Android 15 SQLite): validates the real
  44,614-row seed, paging in 100-row pages and locating a channel's index/page
  (USA page 2 starts at index 100), filters, facets, favourites, CH+/CH− navigation and
  add → favorite → update → delete against Android's SQLite implementation,
  plus local JPEG capture storage and replacing/retaining the channel logo,
  and verifies that URL edits clear stale imported fallback lists while
  name-only edits preserve them. Also covers `syncCatalogue` replacing server
  rows while preserving favorites and locally added channels, and rejecting an
  invalid downloaded database without disturbing the working copy.
- `MainActivitySmokeTest` (Robolectric + Compose + native graphics): launches
  the real `MainActivity` on a 1920×1080 landscape profile, waits for the
  seeded guide, asserts the initial loaded page has **100 channels**, verifies
  controls, counts, the TV → Radio → YouTube → Favorite filter order and the
  `v<version>` guide label, taps
  **Next page** and verifies exactly 100 different
  channels load for page 2 (then Previous restores page 1), opens the editor, returns, opens the
  player error state for a stream-less test channel, returns to the guide,
  opens a YouTube player, verifies the same five-icon toolbar (Select
  channel, Favorite, Mute, Capture and Record), toggles Mute/Unmute in the
  embedded player and asserts neither old back-arrow node exists; denies
  `RECORD_AUDIO`, taps Record TV screen and
  verifies the microphone permission request and the warning that no silent
  recording was started; advances the clock past the auto-hide delay and
  verifies the toolbar and Select channel disappear; a
  mouse-source motion event and an `ACTION_HOVER_MOVE` dispatched through the
  WebView each restore them; then hides the toolbar, dispatches MENU/INFO
  through the real Activity, leaves the ring with D-pad Up, confirms a second
  Up does not reopen the PowerTV overlay, re-enters with D-pad Down alone,
  moves Right twice to Mute, uses OK to toggle Mute/Unmute
  and back, Left twice selects Select channel, and OK opens the guide overlay
  while playback remains active; it asserts the WebView is still attached and
  the player is still present, presses BACK to dismiss the overlay, confirms
  the same player is still active, presses BACK again to close playback and
  return to the normal guide, verifies the **Exit PowerTV?** dialog there
  (Cancel keeps the guide open), and writes the screenshots under
  `build/outputs/screenshots/`.
- `MainViewModelGuideOverlayTest` (Robolectric): verifies that opening the
  channel guide preserves the current player, that dismissing the guide
  returns to it, that choosing another channel clears the overlay and switches
  the player, and that closing the player clears the overlay state.
- `MainActivityPhoneLandscapeTest` (Robolectric + Compose + native graphics):
  runs the real app at **892×412 dp landscape**, asserts the compact Search,
  TV / Radio / YouTube / Favorite icon buttons in that order, the `v<version>`
  guide label, Category / First letter / Country / Sort
  dropdowns, **Page 1 of 447 • 100 channels per page**, the absence of the
  removed **Try PowerPOS — sign up by email** button, and the first-channel card
  are checked without scrolling, and opens the
  searchable category dialog (confirming Favorites is no longer a row there).
- `GitHubUpdateClientTest`, `UpdateInstallerTest` and `UpdateDialogTest`
  (Robolectric; `UpdateDialogTest` uses Compose): parse the latest-release
  JSON, prefer the exact `PowerTV-kotlin-2.93.apk` asset, fall back to another
  APK and the `.sha256` sidecar, and reject drafts, prereleases, insecure URLs
  and releases without an APK. The install test asserts the ACTION_VIEW
  package-archive MIME type, content URI and read grant. The dialog test
  asserts the 2.92 → 2.93 text, release-notes summary, Update/Later/Install
  callbacks, download progress/Cancel and the unknown-sources message.

Desktop checks:

```powershell
python tools/verify_catalogue.py
```

This verifies the exact seed hash, 44,614/20/233 counts, no channel images in
assets, all 653 relative logo paths use the `channels/` server namespace, 120
keyset adjacency checks in both sort orders for several combined filters, and a
temporary-copy simulation of insert/favourite/update/delete. It leaves the
bundled database unchanged.

APK checks already performed on the shipped build: `aapt dump badging`,
`apksigner verify`, APK zip inspection (database hash matches the source, only
the SQLite asset plus Android baseline profiles are under `assets/`), and
`tools/verify_catalogue.py`. Android lint on the release variant reports
0 errors and 25 non-blocking warnings (mostly "newer dependency available"
notices).

Shipped artifact hashes:

| Artifact | SHA-256 |
|---|---|
| `dist/PowerTV-kotlin-3.00.apk` | `25bf5b9d6f51555d8ad22a4e56561059628369cf11c854939047fa87ebc6e0ba` |
| `dist/PowerTV-kotlin-3.01.apk` | `0e596e6aedb9129114e7fa29ef7ec747e1ae9af814378f240515b7c72b24b3a0` |

The 2.94 release was checked on TCL Android TV: the guide header showed
`v2.94`, **Sync Channels** downloaded the server catalogue, and the device DB
contained the updated server rows (channel `568` URL and `famelack…` logo) with 44,614
channels and 114 favourites preserved through the replacement. Details:
[2.94 Sync Channels report](docs/testing/tcl-android-tv-sync-channels-2.94.md).
PowerTV 2.95 was installed over 2.94 on the same TV with data preserved; the
player shows only the bottom-toolbar favorite button and no top-right star.
Details: [2.95 player report](docs/testing/tcl-android-tv-player-favorite-2.95.md).
The 2.96 release installed over 2.95 on TCL Android TV with data preserved
(`versionName 2.96`, `versionCode 296`); its regeneration check confirmed the
adaptive foreground mark is 258 px wide on the 432 px canvas with zero opaque
pixels outside the 72 dp circular mask.
PowerTV 2.97 was installed over 2.96 on the same TV with data preserved; on
the `Cool Farenheit` radio player, D-pad Down/Up changed Wave → EQ → None →
EQ/Wave and persisted the mode, while D-pad Right moved focus to the bottom
toolbar. Details: [2.97 radio D-pad report](docs/testing/tcl-android-tv-radio-dpad-2.97.md).
The 2.98 debug build was installed over 2.97 on TCL Android TV with data
preserved, and the final release APK was then installed over the debug build.
`AMC Thrillers` opened with **Select channel** focused; radio
`Cool Farenheit` opened at **None** with no audio prompt while `RECORD_AUDIO`
was denied, then applied Wave after Down requested and received access; the
`All the K-POP` YouTube player returned from the PowerTV toolbar to YouTube's
native controls on D-pad Up and reopened the toolbar on Down. Details:
[2.98 player focus report](docs/testing/tcl-android-tv-player-focus-2.98.md).
PowerTV 2.99 was installed over 2.98 on the same TV. On `AMC Thrillers`,
**Select channel** was focused while the toolbar was visible; after 7 seconds
idle the toolbar had zero accessibility nodes and focus had returned to the
full-screen surface. Down revealed the toolbar again, Down then Right focused
**Favorite**, and the toolbar auto-hid again after another 7 seconds; Up
revealed it once more. Details:
[2.99 toolbar auto-hide report](docs/testing/tcl-android-tv-player-autohide-2.99.md).
PowerTV 3.00 was installed over 2.99 on the same TV. With `All the K-POP`
playing on YouTube, the guide overlay showed the live video through its
translucent scrim and background frames kept changing while it stayed open;
BACK returned to the same player, and choosing `Allen Birdcam, Pretoria`
switched channels. On direct `AMC Thrillers`, Select channel opened the same
overlay, BACK returned to the AMC player, and choosing `AMC Series Latin
America` from the guide switched playback. Details:
[3.00 guide overlay report](docs/testing/tcl-android-tv-player-guide-overlay-3.00.md).
The 2.93 APK
was installed over 2.92 on HONOR X7 and Xiaomi Pad 5 with
app data preserved and matching on-device hashes. The guide showed `v2.93`
under the PowerTV logo in both the compact X7 header and the roomy Mi Pad
header, while preserving the X7's `k-pop` / All channels / 14 channels and the
Mi Pad's Thailand / All channels / 191 channels views. The TCL updater run to
2.93 is recorded in the TCL section. A final cold-start sweep of official 2.93
on the three reachable devices is in the
[all-device sweep report](docs/testing/all-devices-2.93-sweep.md); the HONOR
Magic 7 Pro remained unreachable over ADB. The 2.92 entries below record the
automatic-update verification on TCL Android TV, HONOR X7 and Xiaomi Pad 5.
The 2.91 entries record the guide filter-order and YouTube D-pad verification
on TCL Android TV, HONOR X7 and Xiaomi Pad 5. The 2.90 entries record the
adaptive launcher-icon
verification on HONOR X7, Xiaomi Pad 5 and HONOR Magic 7 Pro; the Magic 7 Pro
was on its lock screen for that check. The 2.89 entries record the earlier
unified toolbar, mute and Android TV remote-mode verification on the Magic 7
Pro, HONOR X7 and TCL Android TV.

### Real-device check — HONOR Magic 7 Pro (2.80–2.82, 2.85–2.90)

PowerTV **2.80** was installed over 2.75 on an HONOR Magic 7 Pro (`PTP-N49`,
Android 17, 1280×2800, 560 dpi) via ADB. The installed `base.apk` SHA-256
matched `b517768ded6a5fbb2ccc4c66fd9e3403eb99c8567a3499405a371c687a83dc27`,
and existing app data was preserved.

- **Adaptive launcher-icon build installed — visual check pending (2.90):**
  2.90 was installed over the earlier 2.89 build with app data preserved;
  versionCode 290 and installed `base.apk` SHA-256
  `a9cc2e389e98b8862fb4afe6ef918871c0d47b3743e802dd42cdb8250bb65ca3` matched
  the packaged build. The Magic 7 Pro was on its lock screen, so the launcher
  icon was not visually rechecked. Its 2.89 toolbar/mute results below remain
  from the earlier `a187dd6b…` build.
- **Unified YouTube toolbar, mute and Select channel — passed (2.89):** 2.89
  was installed over 2.88 (installed hash
  `a187dd6b868c456c6b27a17c200e67e471b95890cea453ef195c854f9854ebea`), with
  app data preserved. The YouTube music player showed the same five-icon
  toolbar as direct playback: Select channel, Favorite, Mute, Capture TV
  screen and Record TV screen. The top-left and left-middle back arrows were
  gone (**0** back-arrow nodes). Tapping the bottom Favorite changed both star
  icons to **Remove from favorites** and tapping again restored **Add to
  favorites**. A 10.194-second recording showed roughly −20 dBFS music before
  mute, five consecutive 0.5-second windows of digital silence while Mute was
  active, then audio returning after Unmute; the app returned to **Mute audio**.
  Select channel returned to the guide with search `ไม่` and the YouTube filter
  (1 channel) preserved. The test clip was removed. See the
  [unified toolbar](docs/testing/honor-magic7-pro/unified-toolbar-2.89.png) and
  [mute audio analysis](docs/testing/honor-magic7-pro/youtube-mute-audio-analysis-2.89.txt).
- **Guide PowerPOS button removed — passed (2.88):** 2.88 was installed over
  2.87 (installed hash
  `fd3ddad3944b0e6dd6a0dad2dda080438a603bca78dcdde81f8c366af41bec13`), with
  app data preserved. The guide footer ended at the pager and the UI hierarchy
  contained **0** `Try PowerPOS` nodes. The current YouTube filter stayed
  selected with **28 channels** and the cards/thumbnails were unchanged. See
  the [Magic guide footer screenshot](docs/testing/honor-magic7-pro/guide-without-powerpos-2.88.png).
- **Screen recording with sound — passed (2.87):** 2.87 was installed over 2.86
  (installed hash
  `8440db1c9aa54143c2287f8850c8a661a036859308e749856b69de687f072835`), with
  app data preserved. The pre-fix `yt palmmy` recording had only a `vide` track
  and `RECORD_AUDIO` was denied; the app had not asked for it. After revoking
  the permission again, tapping Record in 2.87 showed **Allow PowerTV to record
  audio?**; granting it led to the screen-capture prompt. On the final build
  that prompt pre-selected **Entire screen** and showed **A single app —
  Option disabled for “PowerTV”**. A recorded clip of the playing PALMY video
  contained both `vide` and `soun` tracks; ffmpeg decoded **14.443 s** of stereo
  AAC at 44.1 kHz with peak **−4.89 dBFS** and RMS **−18.5 dBFS**. A second
  attempt with permission already granted opened the screen prompt directly;
  denying it created no recording. See the
  [audio analysis](docs/testing/honor-magic7-pro/recording-audio-analysis-2.87.txt),
  [microphone prompt](docs/testing/honor-magic7-pro/recording-mic-permission-2.87.png)
  and [full-display prompt](docs/testing/honor-magic7-pro/recording-full-display-prompt-2.87.png).
- **Single player back arrow — passed (2.86):** 2.86 was installed over 2.85
  (installed hash
  `9101e71015af903b61d0728c0b868db8d35b31355b95bcad6c331bba05a734b4`), with
  `yt palmmy` and search `yt pa` preserved. In the `yt palmmy` YouTube player
  the only back node was **Back to channel selection** at `[100,597][188,685]`;
  no **Back to guide** player button existed. The header began with the channel
  thumbnail and name. Auto-hide still ran before the mouse wake that showed the
  toolbar. Tapping the left-middle arrow returned to the guide with **All
  channels · 1 channels** and the search intact; no data was changed. See the
  [Magic 7 Pro player screenshot](docs/testing/honor-magic7-pro/player-single-back-2.86.png).
- **Auto-hide/wake, YouTube playback and filter — passed (2.85):** 2.85 was
  installed over 2.82 (installed hash
  `cc8ff3807409bcca691b1cb92803ef0eeae066002f14e30ad847a4697076ec34`), with
  the existing `yt palmmy` channel and search `yt pa` preserved. It reopened
  the YouTube Mix channel and played the real PALMY video with YouTube controls
  (`0:03 / 4:12`), the channel thumbnail, toolbar and new left-middle arrow.
  After a clean 8-second idle both back arrows and the toolbar hid (0 back
  nodes). A mouse-wheel event and, separately, a touch from the hidden state
  restored the full control set; another clean 8-second idle hid both again.
  MENU woke the controls while D-pad Up was consumed by the YouTube WebView
  (player-handled keys only, as documented above). Tapping the left-middle
  arrow returned to the guide with **All channels · 1 channels** and search
  `yt pa`; the YouTube filter then selected red and showed **YouTube channels ·
  1 channels**, with toggling it off restoring the original state. No channel,
  search or favourite data was changed. See the
  [Magic 7 Pro report](docs/testing/honor-magic7-pro-device-test.md),
  [yt palmmy player](docs/testing/honor-magic7-pro/player-yt-palmmy-2.85.png),
  [hidden controls](docs/testing/honor-magic7-pro/player-controls-hidden-2.85.png),
  [mouse wake](docs/testing/honor-magic7-pro/player-mouse-wake-2.85.png) and
  [YouTube filter](docs/testing/honor-magic7-pro/youtube-filter-2.85.png).
- **YouTube icon filter — passed (2.82):** 2.82 was installed over 2.81
  (installed hash
  `0839abe4781e378e890fc162b1681f6cffe3f661821aa6407d5b5110a1ce150f`). With the
  existing guide search `yt pa`, tapping the new icon-only YouTube badge
  selected it in red and the heading changed to **YouTube channels · 1
  channels**. The existing user channel `yt palmmy` — a YouTube Mix / `RD…`
  playlist — matched the filter and its card showed the real first-video
  thumbnail after the Mix fallback. Tapping the badge again returned to **All
  channels** and preserved the search; no channels were added or deleted. The
  badge sits after Favorite and the row still fits in phone landscape. See
  [YouTube filter guide](docs/testing/honor-magic7-pro/youtube-filter-guide-2.82.png)
  and [phone landscape](docs/testing/mi5/youtube-filter-phone-2.82.png).
- **YouTube thumbnail as channel image — passed (2.81):** 2.81 was installed
  over 2.80 (installed hash
  `a174d754b834665d842d9ed7c928fb0f5cc609ba2911af3880279709d97bef02`). Two
  temporary channels with blank logos were added: `YT Thumb Clip`
  (`youtube.com/clip/UgkxU2…`) and `YT Thumb Playlist`
  (`youtube.com/playlist?list=PL1tv…`). The guide automatically displayed the
  guitar video's thumbnail on the Clip card and the playlist's first-video
  artwork on the playlist card, filling the card image area. Both temporary
  channels were then deleted and the guide returned to its original 44,615
  channels. See [YouTube thumbnail guide](docs/testing/honor-magic7-pro/youtube-thumbnails-guide-2.81.png).
- **YouTube Clip video — passed:** added `YT Clip Test` with
  `https://www.youtube.com/clip/UgkxU2HSeGL_NvmDJ-nQJrlLwllwMDBdGZFs`. The
  final 2.80 build shows the actual guitar video frame in a 16:9 player centred
  in the portrait screen with YouTube controls (`0:03 / 4:18`); this is a real
  device screenshot, not audio-only evidence. DevTools on the matching
  diagnostic build measured the iframe at **365×205 CSS px** at 3.5× DPR
  (1280×720 physical, centred y=1043–1760), with
  `paused=false, currentTime=11.61 s, duration=257.24 s, videoWidth=1280,
  videoHeight=720, readyState=4`.
- **Clip range — passed:** at clip end the real screen shows the Replay
  overlay. The video element measured `currentTime=15.000612 s` (the requested
  `start=0&end=15` range) against the 257.241-second source, then paused.
- **YouTube playlist — passed:** added `YT Clip Playlist Test` with
  `https://www.youtube.com/playlist?list=PL1tvQAnmA42ZqMId2hLmLXczhtz0vXn5G`.
  The 2.80 screenshot shows the playlist's video artwork visibly centred; the
  WebView audio player remained `state:started` with `usage=USAGE_MEDIA`.
- **Correction to 2.75:** 2.75 did play audio and expose the player UI, but the
  video was actually black. Its iframe had become 0 px tall because the new
  CSS depended on 100%/vh height that this Honor WebView resolved to zero.
  2.80 sizes the iframe from `innerWidth`/`innerHeight` in device pixels and
  keeps the WebView on a hardware layer.
- All three temporary channels were deleted through the app; the guide
  returned to its original 44,615 channels and temporary on-device files were
  removed. The app was left on the guide.
  See the [HONOR test report](docs/testing/honor-magic7-pro-device-test.md),
  [Clip frame](docs/testing/honor-magic7-pro/youtube-clip-visible-2.80.png),
  [playlist frame](docs/testing/honor-magic7-pro/youtube-playlist-visible-2.80.png)
  and [DevTools measurements](docs/testing/honor-magic7-pro/youtube-video-dom-2.80.txt).

### Real-device check — HONOR X7 (2.83–2.93)

PowerTV **2.83**, **2.84**, **2.85**, **2.86**, **2.87**, **2.88** and then
**2.89** were installed on an HONOR X7 (`JMS-L09`, Android 15, 800×1340, 240
dpi) over USB ADB, with app data preserved from the prior 2.74 baseline. The
earlier 2.89 installed `base.apk` SHA-256 matched
`a187dd6b868c456c6b27a17c200e67e471b95890cea453ef195c854f9854ebea`. The
final 2.89 APK was later installed over it via wireless ADB with app data
preserved; its installed `base.apk` SHA-256 matched
`2e9d3b750683e0c7599ace13ccc445f5fc1a43e821b799016f95e3faf56830d1`. The
2.90 launcher-icon update was later installed over the 2.89 build with data
preserved; its installed hash matched
`a9cc2e389e98b8862fb4afe6ef918871c0d47b3743e802dd42cdb8250bb65ca3`. The
2.91 filter-order update was installed over 2.90 with data preserved; its
installed hash matched
`341bd66c7febfaab0e4d0186c969e2e87df184cadc4e7318ba6b5478355a20cd`. The 2.92
updater build was installed over 2.91 with data preserved; its installed hash
matched
`deaaa0c9525a60759f92aba6ad72bb1cdb70345c2b291b6a0f58d5dac123bb01`. The 2.93
guide-version update was installed over 2.92 with data preserved; its installed
hash matched
`cfcbb0f4ad7d0c572eecb47bb823733a7016adf8cc88036818f8b7d7af44b48d`.

- **Guide version label — passed (2.93):** the compact header showed `v2.93`
  under the PowerTV wordmark. The guide retained search `k-pop`, All channels
  and **14 channels** and the TV, Radio, YouTube, Favorite filter order. See
  the [X7 version label](docs/testing/honor-x7/guide-version-2.93.png).
- **Automatic update check — passed (2.92):** 2.92 opened the saved Stingray
  Today's K-Pop player. After the startup GitHub check, no update prompt was
  shown because the newest published release was still 2.91. Returning to the
  guide kept search `k-pop`, All channels and **14 channels**, with the icon
  order TV, Radio, YouTube, Favorite. No data was changed.
- **Guide filter order and YouTube D-pad entry — passed (2.91):** the compact
  guide showed **TV, Radio, YouTube, Favorite** from left to right (left edges
  18, 90, 162 and 234 px on the 1340×800 display). With the saved search
  `k-pop`, the guide first showed **All channels · 14 channels**. Tapping the
  moved YouTube badge selected it red (`checked=true`) and showed **YouTube
  channels · 2 channels**; tapping it again restored **All channels · 14
  channels**. All categories, letters and countries and Sort: A–Z were
  unchanged, and the All the K-POP card remained focused. The saved All the
  K-POP YouTube player opened with the favorite intact; D-pad Down showed
  PowerTV's ring on Select channel, and OK returned to the guide. No channels
  or favorites were changed. See the [X7 guide icon order](docs/testing/honor-x7/guide-filter-order-2.91.png).
- **Adaptive launcher icon — passed (2.90):** 2.90 installed over 2.89 via
  wireless ADB with app data preserved. In the launcher app drawer, the PowerTV
  icon rendered at the same tile size as neighboring app icons, with the larger
  TV/play adaptive foreground filling the tile instead of the old shrunk bitmap.
  The guide remained on **Favorites + TV**, **25 channels**, blank search. See
  the [X7 launcher icon](docs/testing/honor-x7/launcher-icon-2.90.png) and the
  [masked icon preview](docs/screenshots/launcher-icon-2.90-circle.png).
- **Final 2.89 remote toolbar and YouTube check — passed:** the final APK was
  installed over the earlier 2.89 build with data preserved. Direct **PPTV 36**
  and YouTube **ABC 13 Houston** both showed the same five bottom icons with
  **0** old back-arrow nodes. MENU/INFO opened the app's selection ring on
  Select channel; D-pad Right and OK removed and then restored ABC 13's
  favorite, Right and OK showed **Unmute audio** and restored **Mute audio**,
  and Select channel returned to the guide with search `abc`, the YouTube
  filter and all **8 channels** preserved. The guide was restored to
  **Favorites + TV**, **25 channels**, blank search, with favorite and mute
  restored. The phone test used ADB-dispatched remote keys to exercise the
  final TV path; mute audio level was not remeasured on the X7. No recordings
  or channel edits were made. See the
  [remote ring on Select channel](docs/testing/honor-x7/unified-toolbar-remote-select-2.89.png)
  and [remote ring on Mute](docs/testing/honor-x7/unified-toolbar-remote-mute-2.89.png).
- **Unified YouTube toolbar and Select channel — passed (earlier 2.89 build):**
  the earlier 2.89 build was installed
  over 2.88 with data preserved. While a YouTube piano channel played, the
  player showed Select channel, Mute, Capture and Record in the same toolbar as
  direct playback, plus both favorite stars; there were **0** old back-arrow
  nodes. Tapping the bottom star changed both stars to **Remove from
  favorites** and tapping again restored them. Select channel returned to the
  guide with search `piano`, the YouTube filter selected and **3 channels**
  preserved. The Mute icon was present and the host test verifies its
  Mute/Unmute state; the X7 recording test had near-silent source audio and was
  inconclusive for audio-level proof, so mute audio was verified on the Magic
  7 Pro. The inconclusive X7 test clip was removed; the user's existing 3HD
  recording remained. See the
  [X7 unified toolbar](docs/testing/honor-x7/unified-toolbar-2.89.png).
- **Recording prompt — passed (2.87):** 2.87 installed over 2.86 with data
  preserved. `RECORD_AUDIO` was already granted, so tapping Record TV screen
  opened Android 15's **Start recording or casting with PowerTV?** dialog with
  **Entire screen** preselected and no single-app picker. The prompt was
  cancelled; no recording started and no new file was created. The audio-track
  verification was performed on the Magic 7 Pro. See the
  [X7 recording prompt](docs/testing/honor-x7/recording-full-display-prompt-2.87.png).
- **Single player back arrow — passed (2.86):** 2.86 installed over 2.85 and
  opened the YouTube `Soi Green Mango` channel. With the toolbar visible, the
  only back node was **Back to channel selection** at `[43,382][81,420]`; no
  **Back to guide** player node existed and the header started with the channel
  image and name. Tapping the left-middle arrow returned to the guide with the
  YouTube filter still on and **27 channels**; the search remained blank and no
  data changed. See the
  [X7 player screenshot](docs/testing/honor-x7/player-single-back-2.86.png).
- **Shared auto-hide and wake-up — passed (2.85):** in landscape with the
  YouTube filter selected (**27 channels**), a YouTube `Banyan Food Market`
  player and a direct `3HD` player were each left idle for 8 seconds. The
  **Back to guide** and **Back to channel selection** nodes both disappeared
  along with the toolbar (0 back nodes). A mouse-wheel event (`adb shell input
  mouse scroll 1000 400 --axis SCROLL,-1`) brought the toolbar, footer,
  top-left back arrow and left-middle arrow back. A touch at (1000, 400) also
  restored the complete set after re-hiding. In the direct player a tap while
  visible hid the controls and a tap while hidden restored them. The left-middle
  arrow still returned to the guide. The X7 test temporarily switched the
  YouTube filter off for the direct-player check and restored it to **selected
  · 27 channels** afterwards; no channel or search data was changed. Android's
  `input` shell rejects `HOVER_MOVE` as unknown, so the pure mouse-hover path
  was verified in Robolectric with an `ACTION_HOVER_MOVE` sent through the
  WebView. See [2.85 hidden controls](docs/testing/honor-x7/player-controls-hidden-youtube-2.85.png),
  [mouse wake](docs/testing/honor-x7/player-mouse-wake-youtube-2.85.png),
  [touch wake](docs/testing/honor-x7/player-touch-wake-youtube-2.85.png),
  [direct hidden](docs/testing/honor-x7/player-controls-hidden-direct-2.85.png)
  and [direct toolbar](docs/testing/honor-x7/player-controls-visible-direct-2.85.png).
- **Left-middle back icon — passed (2.84):** with the X7 in landscape and its
  YouTube filter showing **27 channels**, playback controls were allowed to
  auto-hide in both a direct Amarin channel and full-screen YouTube `Banyan
  Food Market`. The new round arrow remained visible at the middle of the left
  edge. Its accessibility node was **Back to channel selection** at
  `[43,382][81,420]` on the 1340×800 display; tapping it returned to the guide
  from both players. The user's YouTube filter, search and channel data were
  preserved, and the app was left on the guide. See
  [YouTube player, controls hidden](docs/testing/honor-x7/player-side-back-youtube-2.84.png),
  [direct player, controls hidden](docs/testing/honor-x7/player-side-back-direct-2.84.png)
  and the [Robolectric player](docs/testing/mi5/player-side-back-phone-2.84.png).
  The always-visible arrow behavior from 2.84 was changed in 2.85 to share the
  toolbar's auto-hide and activity wake-up.
- **YouTube icon filter — passed:** the saved location view showed **190
  channels** before filtering. The YouTube badge appeared after Favorite;
  selecting it turned it red and showed **YouTube channels · 28 channels**
  with real thumbnails. The selection survived the 2.82 → 2.83 update. Tapping
  it off restored **All channels · 190 channels** and the blank search; no
  channels were changed. See
  [X7 YouTube filter guide](docs/testing/honor-x7/youtube-filter-guide-2.83.png).
- **Existing edited channel — 2.82 bug, fixed and passed on 2.83:** the X7's
  `13 Siam Thai` had its editable URL set to `https://youtu.be/0o0HeD840_U…`,
  but the seed row's old HLS URL was still in the hidden `stream_urls` list.
  On 2.82 the YouTube filter matched this channel, yet playback picked direct
  ExoPlayer mode and stayed on the app spinner after 7 seconds. On 2.83,
  without editing the channel again, it opened the embedded YouTube player
  with real controls (`0:00 / 26:55`) and visible video. The app footer read
  **YouTube embed**, and logs reported `YouTube page finished layer=2
  hardware=true`. Untouched YouTube-only `Banyan Food Market` had already
  played its live video on 2.82, confirming WebView playback itself worked.
  See [2.82 spinner](docs/testing/honor-x7/13-siam-thai-direct-spinner-2.82.png),
  [2.83 YouTube video](docs/testing/honor-x7/13-siam-thai-youtube-2.83.png),
  [live Banyan video](docs/testing/honor-x7/banyan-food-market-youtube-2.82.png),
  the [X7 test report](docs/testing/honor-x7-device-test.md) and
  [playback log](docs/testing/honor-x7/playback-log-2.83.txt).
- **Fix and cleanup:** when the editable URL is YouTube, hidden direct streams
  no longer create a direct playback plan. Saving a changed URL also clears
  the hidden imported direct/YouTube fallback lists; name-only and other
  metadata edits keep them. After verification, the YouTube filter was toggled
  off, leaving **All channels (190)**, blank search and the original channel
  data intact.

### Real-device check — TCL Android TV (2.89–2.93)

A TCL Android TV (`Smart TV Pro`, device `G15`, Android 14 / API 34,
3840×2160 panel with a 1920×1080 display override, 320 dpi) was paired over
wireless ADB and upgraded from PowerTV **2.71** to **2.89** (versionCode
289, build 39) with app data preserved. The final installed `base.apk`
SHA-256 matched
`2e9d3b750683e0c7599ace13ccc445f5fc1a43e821b799016f95e3faf56830d1`.

- **Official 2.92 → 2.93 update and guide version label — passed (2.93):** the
  TCL was on the official 2.92 APK with Install unknown apps already Allowed.
  After GitHub reported v2.93, a cold start showed **Update available** over the
  saved All the K-POP YouTube player, with **Update now** focused. OK started
  the download, which passed its SHA-256 check; the app then opened Android's
  package installer directly. The **Do you want to update this app?** prompt
  was confirmed and the installer showed **App installed.** TCL reported
  versionName 2.93, versionCode 293 and installed `base.apk` SHA-256
  `cfcbb0f4ad7d0c572eecb47bb823733a7016adf8cc88036818f8b7d7af44b48d`,
  matching the official release. The guide then showed `v2.93` beside
  `LIVE TELEVISION GUIDE`, the YouTube filter selected, blank search,
  All countries and **4,329 channels**. No channels, favorites, searches,
  filters or recordings were edited; the install permission stayed Allowed.
  Host suite: **57 tests** (46 pure JVM), lint **0 errors / 25 warnings**. See
  the [update dialog](docs/testing/tcl-android-tv/update-available-2.93.png),
  [installer prompt](docs/testing/tcl-android-tv/update-installer-prompt-2.93.png),
  [App installed](docs/testing/tcl-android-tv/update-installed-2.93.png),
  [guide with v2.93](docs/testing/tcl-android-tv/guide-version-2.93.png), and
  the [TCL test report](docs/testing/tcl-android-tv-device-test.md).
- **Automatic GitHub update — passed (2.92):** the TCL first received a local,
  unpublished updater-enabled **2.91** test build (same versionCode 291 and
  debug signature, built from the 2.92 source). After v2.92 was published, a
  cold start reached GitHub's latest-release API (HTTP 200), parsed v2.92 with
  its checksum, and showed **Update available** over the saved All the K-POP
  YouTube player. D-pad Left moved focus to Later and Right back to Update now
  without leaking keys to the player. OK on Update now downloaded the APK,
  verified its SHA-256 and opened Android TV's **Install unknown apps**
  settings; PowerTV was changed from Not allowed to Allowed. The system
  installer prompt followed and the update completed. TCL then reported
  versionName 2.92, versionCode 292 and installed `base.apk` SHA-256
  `deaaa0c9525a60759f92aba6ad72bb1cdb70345c2b291b6a0f58d5dac123bb01`,
  matching the official release. Returning to the guide preserved YouTube
  selected, blank search, All countries and **4,329 channels**; another cold
  start of official 2.92 showed no false prompt. The Install unknown apps
  permission was left Allowed. Host suite: **57 tests** (46 pure JVM), lint
  **0 errors / 25 warnings**. See the
  [update dialog](docs/testing/tcl-android-tv/update-available-2.92.png),
  [unknown-apps permission](docs/testing/tcl-android-tv/update-unknown-sources-2.92.png),
  [installer prompt](docs/testing/tcl-android-tv/update-installer-prompt-2.92.png),
  [guide after the update](docs/testing/tcl-android-tv/guide-after-update-2.92.png),
  and the [TCL test report](docs/testing/tcl-android-tv-device-test.md).
- **Unified YouTube toolbar and remote mode — passed (2.89):** the direct
  player and a real YouTube live channel (**ABC 13 Houston**) both showed the
  same bottom toolbar: Select channel, Favorite, Mute, Capture TV screen and
  Record TV screen, with **0** old back-arrow nodes. While ABC 13 played,
  pressing MENU/INFO after the toolbar auto-hid restored it with the selection
  ring on **Select channel**. D-pad Right selected **Favorite**; OK changed
  both stars to **Remove from favorites** and OK again restored **Add to
  favorites**. Right selected **Mute**; OK showed **Unmute audio** and OK again
  restored **Mute audio**. Left twice returned the ring to **Select channel**,
  and OK returned to the guide with its search and YouTube filter preserved.
  The TCL's original **7on** search, **All channels** filter and **3 channels**
  were restored afterwards; its favorite and mute states were also restored.
  The shared YouTube mute command was audio-level verified on the Magic 7 Pro
  recording; the TCL test verified the Mute/Unmute UI and saved state. See the
  [remote ring on Favorite](docs/testing/tcl-android-tv/unified-toolbar-remote-favorite-2.89.png),
  [remote ring on Select channel](docs/testing/tcl-android-tv/unified-toolbar-remote-select-2.89.png),
  [restored guide](docs/testing/tcl-android-tv/guide-restored-2.89.png), and the
  [TCL test report](docs/testing/tcl-android-tv-device-test.md).
- **YouTube D-pad entry and guide filter order — passed (2.91):** 2.91
  (build 41) installed over 2.90 with data preserved and installed `base.apk`
  SHA-256
  `341bd66c7febfaab0e4d0186c969e2e87df184cadc4e7318ba6b5478355a20cd`. The
  saved **All the K-POP** YouTube player opened with the footer hint
  `YouTube embed • D-pad Down: app controls • BACK: guide`. After the toolbar
  auto-hid, one D-pad Down showed PowerTV's toolbar with the ring on **Select
  channel**. D-pad Up hid the app toolbar and returned the key to YouTube;
  another Down plus Right twice selected **Mute**. OK switched both the icon
  and accessibility name to the muted state, a second OK restored **Mute
  audio**, Left twice returned the ring to Select channel, and OK reached the
  guide. The guide showed **TV → Radio → YouTube → Favorite**, with YouTube
  selected, All categories/letters/countries, blank search and **4,329
  channels**; All the K-POP was focused. No channels, favorites, search or
  filter selections were edited; mute was toggled and restored. The host suite
  passed **47 tests** (43 pure JVM), lint **0 errors / 25 warnings**. See the
  [D-pad Down entry](docs/testing/tcl-android-tv/youtube-dpad-down-2.91.png),
  [ring on Mute](docs/testing/tcl-android-tv/youtube-dpad-mute-ring-2.91.png),
  [muted state](docs/testing/tcl-android-tv/youtube-dpad-muted-2.91.png),
  [guide after the D-pad flow](docs/testing/tcl-android-tv/guide-after-dpad-2.91.png),
  and the [TCL test report](docs/testing/tcl-android-tv-device-test.md).

### Real-device check — Xiaomi Pad 5 (Mi 5 tablet)

The core functional workflow was tested on a Xiaomi Pad 5 (`21051182G`,
Android 13, 2560×1600) during development. Before the 2.90 icon check, the last
fully tested on-device release on the Mi Pad was **2.73**, installed after
updating from 2.72 and verified to launch; its on-device `base.apk` SHA-256
matched the shipped artifact.
**2.74**, **2.75**, **2.80**, **2.81**, **2.82**, **2.83**, **2.84**, **2.85**, **2.86**, **2.87**, **2.88**, **2.89**, **2.90**, **2.91**, **2.92** and **2.93** were
built and tested on the host; the Mi Pad's ADB connection dropped before those
releases could be fully re-verified, so full functional re-verification on the
Mi Pad remains pending. **2.90** was later installed over the final 2.89 build
on the reconnected Mi Pad (installed hash `a9cc2e38…` with data preserved); the
second home page showed the adaptive PowerTV icon at normal tile size, and the
app launched to its saved **FUEL TV** player with the five-icon toolbar and
favorite intact. **2.91** was later installed over 2.90 on the Mi Pad (installed
hash `341bd66c…` with data preserved); its roomy guide showed the filter order
**TV, Radio, YouTube, Favorite** while preserving the Thailand country filter,
blank search, All channels, 191 channels and the FUEL TV favorite. **2.92** was
installed over 2.91 on the Mi Pad (installed hash `deaaa0c9…` with data
preserved); it opened the saved CH7on player and showed no update prompt while
GitHub's latest release was 2.91. Returning to the guide kept Thailand, blank
search, All channels and **191 channels**. **2.93** was installed over 2.92 on
the Mi Pad (installed hash `cfcbb0f4…` with data preserved); its roomy header
showed `v2.93` beside LIVE TELEVISION GUIDE, and the guide kept Thailand, blank
search, All channels and **191 channels**. See the
[Mi Pad version label](docs/testing/mi5/guide-version-2.93.png). 2.80–2.82 and
2.85–2.89 were functionally verified on a HONOR Magic 7 Pro, 2.82–2.93 on a
HONOR X7, the 2.90 launcher icon, 2.91 filter order, 2.92 update check and 2.93
version label on the Xiaomi Pad 5, and 2.89 and 2.91–2.93 on a TCL Android TV.
The 2.91 filter-order and D-pad release was
verified on the TCL, HONOR X7 and Xiaomi Pad 5. The HONOR Magic 7 Pro 2.89
check used the earlier `a187dd6b…` build, before the final 2.89 APK's Android TV
remote-mode addition. The Magic 7 Pro also accepted the 2.90 install but was
locked. Verified on the device:

- adaptive launcher icon rendered at the standard launcher tile size with the
  larger TV/play mark (2.90 on HONOR X7 and Xiaomi Pad 5);
- first-launch database copy and the 44,614-channel guide, with real server
  logos and placeholders for channels without logos;
- D-pad traversal with a visible cyan focus ring on cards, and search-bar focus
  that does not open the keyboard until it is activated;
- the Search dialog (`BBC` → 111 results), plus keyboard hide on close;
- **Add → Edit → Delete** of a test HLS channel through the real UI, restoring
  the guide to 44,614 rows;
- HLS playback with visible video frames and the earlier five-button toolbar;
  tapping the center Select channel icon returned to the guide, and the quick
  star added/removed the favourite while staying in playback (2.53–2.55);
- toolbar simplification: playback of `Cool Farenheit` showed only the accent
  **Select channel**, **Favourite** and **Mute** icons. The accessibility tree
  contained no Previous/Next channel nodes; those two buttons were removed
  (2.59). CH+/CH− hardware zapping remains in the key handler;
- guide focus restoration: opened `.977 90s` from the second visible row, then
  pressed BACK. The guide returned with that channel's row at the top
  (`+TV`, `.977 80s`, `.977 90s`, …) so the played card is focused/scrolled
  into view instead of the previous first row. Select channel uses the same
  close-player path (2.60);
- startup resume: in Thailand, searched **BBC** (one result), opened **BBC**,
  force-stopped the app, and launched it again. It automatically played BBC
  (BBC News video) without any tap; BACK then returned to the guide with
  `Search: “BBC”`, 🇹🇭 Thailand, **All types (1) · TV (1) · Radio (0)** and the
  same single **BBC** channel (2.61);
- Wave/EQ colours: playing `Cool Farenheit` showed the **Wave** mode with a
  cyan/mint trace, label and glow. Tapping the stage switched to **EQ** with
  warm amber/gold bars, reflection, glow, label and gold logo ring (2.63);
- last play config: after switching `Cool Farenheit` to **EQ** and tapping
  Mute, a force-stop and cold start auto-played the radio station in the warm
  EQ palette with the accent-tinted muted icon still active. The mute state
  and visualizer mode survived the restart on the device (2.64);
- compact guide chrome: the new **All categories** dropdown sits in the
  search/country/sort row and replaces the category chip strip. On the Mi 5
  the searchable dialog found `News` (1 channel); picking it filtered the guide
  to **News · 1 channels**, and All categories restored the 191-channel view.
  In the 892×412 dp phone-landscape Robolectric check the compact Search,
  Add and Category / Type / Country / Sort dropdowns leave the first row of
  **five channel cards visible without scrolling** (2.65);
- icon-only filters: **TV**, **Radio** and the **Favorite** star are three
  square icon-only toggles with no text or counts. The category dialog lists
  only All categories and categories (no Favorites row). On the Mi 5, selecting
  the TV icon changed the heading to **TV channels · 155 channels**; turning on
  the star while TV stayed active showed **Favorites · TV · 0 channels** with
  both icons selected. Turning the star off and then TV off restored **All
  channels · 191 channels**. The 892×412 dp phone-landscape check still shows
  five channel cards in the first row with the three icons beside the
  Category / Country / Sort dropdowns (2.66);
- TV screen capture: with **BBC** video playing, the bottom toolbar showed a
  camera icon beside Select channel / Favourite / Mute. Tapping it hid the
  controls, captured the actual video frame and opened **Use captured screen
  as channel image?** with a real-frame preview and **Keep current** / **Use
  as image** buttons. Confirming saved the image locally; BACK showed the BBC
  guide card displaying the captured picture. After force-stop and cold start,
  BBC auto-played again and the captured image was still on its guide card
  (2.67);
- TV recording: with **BBC** playing, tapping the red Record icon opened
  Android's **Start recording or casting with PowerTV?** prompt. After **START
  NOW**, a red dot blinked at the top-right corner while the foreground-service
  notification was active. Pressing **BACK** once stopped the recording and
  stayed in the player. The saved clip
  `DCIM/PowerTV/PowerTV_BBC_20261227_130932.mp4` (2,494,230 bytes) contains
  both an `avc1` video track and an `mp4a` audio track: container duration
  **7.639 s**, video 7.419 s, audio 7.639 s. The test clip was removed and app
  data cleared afterwards (2.68);
- exit confirmation: on the guide, pressing BACK opened **Exit PowerTV?** with
  “Close the app? Your favorites, search, and last played channel are saved
  on this device.” and **Cancel** / **Exit** buttons. Cancel closed the dialog
  and kept the guide open; BACK again reopened the dialog, and Exit closed the
  app. Data was preserved (2.69);
- first-character filter: the **All letters** dropdown opened **Filter by
  first character** with All letters, `# — numbers & symbols`, and A–Z rows.
  Choosing **C** on the Thailand guide produced **Letter: C · 22 channels**;
  every visible channel name started with C (case-insensitive), including
  `CBS News`, `CH3 Family Radio` and `Channel 8 Thailand`. Force-stop and
  restart restored **Letter: C · 22 channels** from the saved guide view. The
  892×412 dp phone-landscape check still showed five fully visible channel
  cards with the new All letters dropdown in the compact filter row (2.70);
- true pagination: with **🇺🇸 United States** selected, the guide reported
  **8325 channels** and the pager read **Page 1 of 84 • 100 channels per page**.
  Page 1 started with `#ds106radio`, `.977 80s`, `.977 90s`, …. Tapping **Next
  page** showed **Page 2 of 84** and a different set starting `102.3 The Wolf`,
  `102.5 Jack FM`, `102.5 KZOK`, …; **Previous page** returned to page 1 with
  its original channels. The 892×412 dp phone check still shows five fully
  visible first-row cards with the pager reading Page 1 of 447 • 100 channels
  per page (2.71);
- **CH7on silent reconnection (2.72):** opened CH7on from the Thailand guide and
  confirmed live video (channel-7 HD frame with `LIVE` bug). A temporary bad
  Private DNS entry forced ExoPlayer error **2001** while ADB stayed alive.
  The app logged `silent reconnect round=1 waitMs=1000`; the on-device screen
  during the retry was a black player with **only the buffering spinner** and
  no error panel (`error_like_nodes=0`). After DNS was restored, CH7on
  returned to live video without pressing anything. During a sustained
  outage the app logged retries **1–6** with waits **1000, 2000, 4000, 8000,
  15000, 30000 ms** and only then showed **Playback unavailable** (“This stream
  could not be reached…” with **Try again** and **Back to guide**). After DNS
  was restored, tapping **Try again** resumed the live video. Temporary DNS,
  proxy and package-verifier settings were restored to `null`; the staged APK
  was removed and CH7on is left playing. Evidence: [reconnecting](docs/testing/mi5/ch7on-reconnecting-2.72.png),
  [reconnected](docs/testing/mi5/ch7on-reconnected-2.72.png),
  [error after retries](docs/testing/mi5/ch7on-error-after-retries-2.72.png),
  [after Try again](docs/testing/mi5/ch7on-after-retry-2.72.png) and
  [the retry log](docs/testing/mi5/ch7on-reconnect-log-2.72.txt);
- **Splash screen (2.73):** on the Mi Pad 5 (Android 13, 360 dpi) a cold launch
  of 2.72 showed the old full-bleed launcher bitmap clipped by Android 12's
  central 192 dp splash mask — only the top of the **PowerTV** wordmark was
  visible. After installing 2.73, the cold-launch capture shows the complete
  circular PowerTV badge, TV/play mark and **PowerTV** wordmark centred inside
  the splash circle with no crop. The dedicated 864 px `splash_icon` is drawn
  from the 512 px launcher icon at 600/864 scale and masked to the 192 dp safe
  circle. Evidence: [before](docs/testing/mi5/splash-cropped-before-2.73.png),
  [fixed](docs/testing/mi5/splash-fixed-2.73.png);
- **PowerPOS link (2.74):** the guide shows
  **Try PowerPOS — sign up by email** directly below the pager in the
  Robolectric smoke and 892×412 dp phone-landscape tests; the button is
  displayed and D-pad focusable, and its action opens
  `https://powerplayx.com/PowerPOS/`. The live page redirects to PowerPOS
  sign-in with a **Create your demo shop** button; the email signup form at
  `signup.php` returned HTTP 200 and asks for email plus password. The
  powerplayx.com homepage PowerPOS card was updated to the same link and
  bilingual **Try PowerPOS — sign up by email** label. On-device install of
  2.74 was not completed because the tablet dropped off ADB during this task.
- **YouTube Clip and playlist URLs (2.75):** the pure PlaybackResolverTest
  cases verify a `/playlist?list=…` link becomes a `videoseries` playlist
  embed, a watch/music.youtube.com URL with `list=` keeps the current video
  and carries the list, and a `/clip/…` link is planned as a clip instead of
  a direct stream. A live check of the real app resolver fetched
  `youtube.com/clip/Ugkxv7BLucV2Yhqej6SGjNBs9nxjlujf2vaF` and produced
  `https://www.youtube-nocookie.com/embed/oxk3gWznyI8?autoplay=1&playsinline=1&rel=0&modestbranding=1&start=0&end=15`
  (1.16 s); that embed returned HTTP 200. The playlist embed for
  `PL1tvQAnmA42ZqMId2hLmLXczhtz0vXn5G` returned HTTP 200 and YouTube oEmbed
  identified it as “Day Loading 🍸”. The 2.75 on-device check on the HONOR
  initially showed audio only; the **2.80 video-rendering fix passed on the
  same device (see above)**. A temporary live JVM test was removed after the
  host check. At that point the suite was 42 tests; the current suite is
  **57 tests**, lint **0 errors**.
- mute toggle: while `3HD` was playing, tapping the VolumeUp icon switched it
  to an accent-tinted VolumeOff icon and its accessibility label to “Unmute
  audio”; tapping again returned to VolumeUp (“Mute audio”). The player was
  left unmuted (2.55);
- TV/Radio filter: on the Thailand guide the chips read **All types (191)**,
  **TV (155)**, **Radio (36)**. Tapping **Radio** opened **Radio channels**
  with **36 channels** (Thai FM stations such as `103 Like FM`, `Cool
  Farenheit`, `Smooth FM 105.5`); tapping **TV** opened **TV channels** with
  **155 channels**; **All types** restored **All channels · 191 channels**
  (2.56);
- real audio visualizer: from the Radio filter, playing `Cool Farenheit`
  showed the real oscilloscope **Wave** and then the real FFT **EQ**; tapping
  cycled **Wave → EQ → None → Wave** (the off state shows “Visualization off”
  and no drawing). Captures 450 ms apart differed in both Wave and EQ modes.
  Without `RECORD_AUDIO` the stage showed **AUDIO ACCESS NEEDED**; tapping
  opened the Android prompt, and allowing it started the real Wave (2.58);
- channel options popup has a visible top-right **X** and bottom **Close**
  button; both dismissed the popup back to the Thailand guide without BACK
  (2.54);
- YouTube-only fallback (`Euronews Albania`) reaching active Chromium audio
  playback (AAudio state `started`); BACK returned to the guide and stopped it.
- **Startup location filter (2.51):** after clearing app data and revoking
  location, the first start showed the Android approximate-location prompt.
  Allowing it detected 🇹🇭 Thailand and opened the guide filtered to Thailand
  with **191 channels**. Adding one favourite and restarting skipped location
  detection and opened with **All countries / 44,614 channels / Favorites (1)**;
  removing the favourite and restarting applied Thailand / 191 again.

The full report, screenshots and the touch-mode caveat for TV-only focus
behaviour are in [docs/testing/mi5-device-test.md](docs/testing/mi5-device-test.md).
The temporary test channel was removed, the test APK was deleted from the
tablet's Download/tmp folders, and the temporary package-verifier settings were
restored.

## Release notes and limitations

- `dist/PowerTV-kotlin-3.01.apk` is debug-signed; see the install note above.
- The app has no accounts, analytics, ads, background playback service or
  server-side sync. Channel management is intentionally local-only.
- The old web player's menu/behaviour is not carried over one-for-one; this is a native
  TV-first rewritten guide.
- The 3.00 release is verified on TCL Android TV; the 3.01 release was
  verified on an HONOR JMS-L09 phone (installed over 3.00 with app data
  preserved). Earlier releases were also checked on HONOR X7 and Xiaomi Pad 5.
  The original development work on the Xiaomi Pad 5 ran in Android touch mode;
  that tablet's first D-pad key exits touch mode, so programmatic focus behaves
  differently there. On the TCL Android TV the non-touch guide and player focus
  paths were exercised with remote keys. See the real-device checks above and
  [PlayerScreen.kt](app/src/main/java/com/powerplayx/powertv/ui/screens/PlayerScreen.kt).

For implementation details, start with [MainViewModel.kt](app/src/main/java/com/powerplayx/powertv/ui/MainViewModel.kt),
[ChannelRepository.kt](app/src/main/java/com/powerplayx/powertv/data/ChannelRepository.kt) and
[PlaybackResolver.kt](app/src/main/java/com/powerplayx/powertv/playback/PlaybackResolver.kt).
