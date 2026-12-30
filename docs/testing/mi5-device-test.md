# PowerTV real-device test — Xiaomi Pad 5 (Mi 5 tablet)

Date: 2026-12-26; 2.90 retest 2026-12-29; 2.91 retest 2026-12-30 (Asia/Bangkok)

| | |
|---|---|
| Device | Xiaomi Pad 5 (`21051182G`, codename `nabu`) |
| Android | 13 / API 33 |
| Display | 2560×1600, density 360, landscape during the session |
| Connection | Wireless debugging (`adb-c5e9a38d-J3QEtO._adb-tls-connect._tcp` for the 2.90–2.91 retests; earlier `adb-c5e9a38d-8tHF21`, 192.168.1.114:37579) |
| Final release APK | `dist/PowerTV-kotlin-2.91.apk` (versionName 2.91, versionCode 291) |
| On-device APK SHA-256 | `341bd66c7febfaab0e4d0186c969e2e87df184cadc4e7318ba6b5478355a20cd` (current installed build: 2.91) |
| Earlier fully tested build | 2.73, installed `base.apk` SHA-256 `091e3d1e19aecab437e6b8efb597d944e7b49cfc4ec2b9db7f9f3be407c25480` (the functional workflow below) |
| 2.90 final APK SHA-256 | `a9cc2e389e98b8862fb4afe6ef918871c0d47b3743e802dd42cdb8250bb65ca3` (adaptive launcher icon verified on HONOR X7 and Xiaomi Pad 5; installed on HONOR Magic 7 Pro but lock screen prevented an icon check; TCL remains on 2.89) |
| 2.91 release APK SHA-256 | `341bd66c7febfaab0e4d0186c969e2e87df184cadc4e7318ba6b5478355a20cd` (guide filter order verified on Xiaomi Pad 5, TCL Android TV and HONOR X7; YouTube D-pad entry verified on TCL and X7) |

The 2.91 installed `base.apk` SHA-256 was read back from
`/data/app/.../com.powerplayx.powertv-.../base.apk` after installation; the
2.90 hash remains recorded above.

The core guide/CRUD/playback workflow below was tested on the tablet during
development (pre-release build, versionName 3.0.0, versionCode 300). The
version scheme was then changed to `2.5 + build/100`; 2.50 was the first GitHub
release, 2.51 added the startup location country filter, 2.52 replaced the
player's text buttons with icon-only Previous channel / Select channel / Next
channel controls, 2.53 added a quick favourite star, 2.54 added visible Close
buttons to the channel options popup, 2.55 added a mute toggle icon to the
player bottom toolbar, 2.56 added TV / Radio filter chips, 2.57 added an
audio-only visualizer stage, 2.58 makes it use the real audio stream, 2.59
removed the Previous channel and Next channel buttons from the player toolbar,
2.60 returns the guide to the channel that was just playing, 2.61 saves the
guide view and reopens the last played channel on the next cold start, 2.62
increases paging to **100 channels per page**, and **2.63** gives **Wave** a
cool cyan/mint palette and **EQ** a warm amber/gold palette, 2.64 saves the last
player config (mute and Wave/EQ/None mode) locally, 2.65 replaces the category
chip strip with a searchable **All categories** dropdown and uses compact
guide chrome so phone landscape shows channel cards immediately, 2.66
separates **Favorites** from Category and turns TV / Radio / Favorite into
icon-only toggles, 2.67 adds a player toolbar camera button that asks before
using a captured TV screen as the channel image, and **2.68** adds a Record
button that writes channels to MP4 in `DCIM/PowerTV` with a blinking red dot
and stops on BACK; **2.69** asks **Exit PowerTV?** before closing the app,
and **2.70** adds the **All letters** first-character filter; **2.71** replaces
infinite auto-loading with real 100-row pages and Previous/Next page controls;
**2.72** adds silent auto-reconnect for transient direct-stream failures;
**2.73** fixes the cropped Android 12+ splash screen; **2.74** adds a
**Try PowerPOS - sign up by email** link in the guide and on the website
PowerPOS card; **2.75** accepts YouTube Clip and playlist URLs in the Stream
URL field; **2.80** fixes YouTube video rendering on the HONOR WebView;
**2.81** uses YouTube thumbnails as channel images; **2.82** adds an icon-only
YouTube channel filter and resolves Mix (`RD…`) playlist thumbnails; **2.83**
makes the editable primary URL win over stale hidden direct-stream fallbacks
and clears those fallbacks when a URL is saved; **2.84** adds a round
back-to-channel-selection icon at the middle of the player's left edge;
**2.85** makes that icon auto-hide with the toolbar and restores the full
controls on mouse/touch/key activity; **2.86** removes the duplicate top-left
player back arrow, leaving the left-middle arrow as the sole player back arrow.
**2.87** requests audio-capture permission before screen recording, forces
full-display capture on Android 14+, and refuses to save silently video-only
recordings; **2.88** removes the **Try PowerPOS — sign up by email** button
from below the guide pager; **2.89** unifies the player toolbar across direct
and YouTube playback, adds working YouTube mute via iframe commands, and
removes the left-middle back arrow so Select channel or system BACK returns to
the guide. The last on-device release is 2.73 (hash above); CH7on silent
reconnection was tested on 2.72 and the splash screen on 2.73. The Mi Pad
dropped off ADB before 2.74/2.75 could be installed; 2.75 was separately
tested on a HONOR Magic 7 Pro (audio only, video fixed in 2.80, which passed
on that device).

## Results

| Area | Result | Evidence |
|---|---|---|
| Install and launch | Passed. Initial launch copied the bundled 44,614-row database; subsequent launches opened the existing copy. The final 2.73 release installed over 2.72 through File Manager (UPDATE then system UPDATE; data preserved). The installed `base.apk` SHA-256 matched the shipped 2.73 artifact. | — |
| Install 2.74 | Pending. The 2.74 APK was built, packaged and UI-tested, but the tablet dropped its USB ADB transport (offline) and stopped advertising wireless debugging before the File Manager update; the installed build remains 2.73 with the matching hash above. | - |
| 100 results per page (2.62) | Passed in Robolectric/JVM tests: the real `MainActivity` smoke test reads `MainViewModel.state.channels.size` after the first load and asserts **100**; `ChannelRepositoryTest` loads 100 rows at offset 0 and 100 more at offset 100 with no overlap. The final APK was installed and launched on the tablet. | — |
| Different Wave / EQ colours (2.63) | Passed. From the Thailand guide, filtered Radio and played `Cool Farenheit`. Wave showed a cyan/mint oscilloscope trace, cyan label/status and cool blue/teal glow. Tapping the stage switched to EQ with cream → gold → amber bars, amber reflection, warm orange/gold glow, gold label/status and a gold logo ring. | [Cyan Wave](mi5/audio-wave-2.63.png), [Amber/gold EQ](mi5/audio-eq-2.63.png) |
| Last play config saved locally (2.64) | Passed. With `Cool Farenheit` playing, switched Wave → **EQ** and tapped **Mute**; the EQ palette and accent muted icon were captured. Force-stopped and cold-started: the saved channel auto-played still in amber **EQ**, visualizer muted (no waveform amplitude, accent VolumeOff icon). The mute and visualizer-mode settings persisted. Cleanup switched back to Wave and unmuted; Favorites (0) and the All types Thailand guide were left displayed. | [Muted EQ](mi5/player-muted-eq-2.64.png), [Restored config](mi5/restored-last-play-config-2.64.png) |
| Category dropdown + compact chrome (2.65) | Passed. On the Mi 5 the **All categories** button sits in the search/country/sort row; opening it showed the searchable **Filter by category** dialog. Typing `news` found **News — 1 channels**; picking it closed the dialog and filtered the guide to **News · 1 channels** with **All types (1)**. Searching the picker for `all` and picking All categories restored the Thailand 191-channel view. In the Robolectric **892×412 dp phone landscape** test, compact Search + Add and Category / Type / Country / Sort dropdowns leave the first row of **five channel cards** displayed without scrolling. | [Tablet guide](mi5/guide-category-dropdown-2.65.png), [Category dialog](mi5/category-dropdown-2.65.png), [Phone landscape](mi5/phone-landscape-guide-2.65.png) |
| Separate Favorites + icon-only TV / Radio / Favorite (2.66) | Passed. The category dropdown now lists only All categories and categories (no Favorites row); **Favorites**, **TV** and **Radio** are three icon-only toggles with accessibility names TV channels / Radio channels / Favorite channels. On the Mi 5, selecting the TV icon showed **TV channels · 155 channels** and a checked TV toggle. With TV active, tapping the star showed **Favorites · TV · 0 channels** while both icons stayed selected. Turning the star off returned TV 155; turning TV off restored **All channels · 191 channels**. The 892×412 dp phone-landscape test still shows five channel cards, with the three icons first in the compact filter row. | [Icon-only guide](mi5/guide-icon-filters-2.66.png), [TV selected](mi5/icon-filter-selected-2.66.png), [Category dialog](mi5/category-dropdown-2.66.png), [Phone landscape](mi5/phone-landscape-guide-2.66.png) |
| Capture TV screen as channel image (2.67) | Passed. Playing **BBC** video, the toolbar exposed a camera **Capture TV screen** button beside Select channel / Favourite / Mute. Tapping it hid the controls, captured the real video frame from the ExoPlayer SurfaceView, and showed **Use captured screen as channel image?** with a preview of the actual video (not black / not the overlay) plus **Keep current** and **Use as image**. Confirming **Use as image** closed the dialog; BACK showed the BBC card in the search guide displaying the captured frame. After force-stop and cold start, BBC auto-played and the captured image was still on its card. App data was then cleared to restore the original channel images and leave a clean Thailand guide. | [Capture toolbar](mi5/player-capture-toolbar-2.67.png), [Confirmation](mi5/capture-confirm-2.67.png), [Captured card](mi5/captured-channel-image-2.67.png), [Persisted](mi5/captured-channel-image-persisted-2.67.png) |
| Record channel to MP4 + red dot + BACK stops (2.68) | Passed. With BBC playing, tapping the red **Record TV screen** icon opened Android's **Start recording or casting with PowerTV?** prompt; **START NOW** started the foreground ScreenRecordingService. A red dot blinked at the top-right corner (red-channel samples across three captures: 71 → 149 → 202) while recording. After about 7.6 s, pressing **BACK** stopped recording and left the player open. `DCIM/PowerTV/PowerTV_BBC_20261227_130932.mp4` was saved (2,494,230 bytes): an MP4 with avc1 video and mp4a audio; container 7.639 s, video 7.419 s, audio 7.639 s. A second BACK leaves the player as usual. The test clip was removed and app data cleared afterwards. | [Recording red dot](mi5/record-indicator-2.68.png) |
| Confirm before exit (2.69) | Passed. BACK from the player returned to the guide normally; BACK on the guide opened **Exit PowerTV?** with “Close the app? Your favorites, search, and last played channel are saved on this device.”, **Cancel** and **Exit**. Cancel closed the dialog and kept the guide open. BACK again reopened the dialog; tapping Exit closed the app (focus returned to the previous task). App data was preserved. | [Exit confirmation](mi5/exit-confirm-2.69.png) |
| First-character filter (2.70) | Passed. On the clean Thailand guide the **All letters** button sat between Category and Country. Opening it showed **Filter by first character** with All letters, `# — numbers & symbols`, and A–Z rows (with per-row “Starts with …” subtitles). Selecting **C** changed the button to **Letter: C** and the guide to **22 channels**; visible channel names all started with C (case-insensitive): `carac1`, `CBS News`, `CH3 Family Radio`, `CH5 05`, `CH7on`, `Channel 8 Thailand`. Force-stop and cold start restored **Letter: C · 22 channels**. Phone-landscape test at 892×412 dp still shows five fully visible channel cards with All letters in the compact row. | [First-letter filter](mi5/first-letter-filter-2.70.png), [First-letter dialog](mi5/first-letter-dialog-2.70.png), [Phone landscape](mi5/phone-landscape-first-letter-2.70.png) |
| True pagination — 100 channels per page (2.71) | Passed on the saved **🇺🇸 United States** guide: summary **8325 channels**; pager **Page 1 of 84 • 100 channels per page**. Page 1's first visible cards were `#ds106radio`, `.977 80s`, `.977 90s`, `.977 Comedy`, `.977 Country`. Tapping **Next page** showed **Page 2 of 84** with a different first row: `102.3 The Wolf`, `102.5 Jack FM`, `102.5 KZOK`, `102.5 The Bone`, `102.5 The Game`. Tapping **Previous page** returned to Page 1 with the original rows. 84 pages = ceil(8325 / 100). The Robolectric smoke test reads ViewModel state: page 1 has exactly 100 channels and pageCount 447 for all 44,614; Next loads 100 different channels and Previous restores the original first 100. | [USA page 1](mi5/usa-pagination-2.71.png), [USA page 2](mi5/usa-pagination-page2-2.71.png), [Phone landscape pager](mi5/pagination-phone-2.71.png) |
| Guide / server images | Passed. Real logos loaded for cards such as `&TV`, `+TV`, `.black`, `.red`, `.sci-fi`, `BBC` and `BBC Alba`; missing logos used the local placeholder. | [Final guide](mi5/final-guide.png), [BBC results](mi5/bbc-results.png) |
| Search | Passed. Tapping the search bar opens a dialog with the keyboard. Typing `BBC` produced 111 results; typing `Mi5` after adding a test channel produced one. Closing the dialog no longer leaves the keyboard above the guide. | [Search dialog](mi5/search-dialog.png), [BBC results](mi5/bbc-results.png) |
| Add channel | Passed. `Add channel` opened the editor; entered `Mi5 Test TV` and the Mux test HLS URL; saving returned to the guide with 44,615 channels. | [Add editor](mi5/add-channel-editor.png) |
| Edit channel | Passed. Opened the test card's ⋮ menu → Edit channel, changed the name to `Mi5 Test TV2`, and saved. The filtered guide showed the updated name. | — |
| Delete channel | Passed. ⋮ → Delete channel → confirmation removed the test row; the `Mi5` search then showed “No channels found”; Clear filters restored 44,614 channels. | — |
| HLS playback | Passed on 2.55. Thai channel `3HD` played full-screen (portrait). The bottom controls are icon-only: Previous channel, accent-coloured Select channel (TV icon), Next channel, Favourite star, then Mute audio (VolumeUp) — there is no pause or text-labelled control. Tapping Select channel returned to the guide with the Thailand filter still applied. | [Five-button player controls](mi5/player-controls-2.55.png) |
| Player toolbar — Previous/Next removed (2.59) | Passed. Playing radio `Cool Farenheit` showed only three bottom-toolbar icons: accent Select channel (TV), Favourite star and Mute audio. The accessibility tree contained `Back to guide`, `Add to favorites`, `Select channel`, `Mute audio` and no `Previous channel` or `Next channel` nodes. The Previous/Next UI buttons were removed; CH+/CH− hardware key zapping remains in the key handler. | [Three-button player toolbar](mi5/player-controls-2.59.png) |
| Guide focus restoration (2.60) | Passed. From the All-types guide with row 1 visible (`#1 HITS 70s`, `#ds106radio`, `&TV`, …), opened `.977 90s` from the second row and pressed BACK. The guide returned with the played channel's row at the top (`+TV`, `.977 80s`, `.977 90s`, `.977 Comedy`, `.977 Country`), instead of resetting to row 1. Opening `+TV` via the Select channel icon also returned to its row. The test tablet is in touch mode, so the focus highlight itself remains a physical D-pad/TV check; the card is scrolled into view and receives the request-focus target in non-touch mode. | — |
| Startup search + view restore (2.61) | Passed. On the Thailand guide, searched **BBC** and applied it; the view showed `Search: “BBC”`, **All types (1) · TV (1) · Radio (0)**, **All channels · 1 channels**, and the single **BBC** card. Opened BBC, force-stopped the app, launched it again: BBC auto-played, and after BACK the guide showed exactly the same search text, country flag, counts and BBC card. The saved view contained query + country + type/category/favourites/sort, not just the raw query. | [Restored search](mi5/restored-search-2.61.png) |
| Autoplay last played channel (2.61) | Passed. After opening BBC once and force-stopping the app, a cold start automatically reopened BBC and played the BBC News stream without any tap (screenshot shows live video). The app was left on the restored BBC search guide after pressing BACK. | [Autoplay BBC](mi5/autoplay-last-channel-2.61.png) |
| Quick favourite (2.53) | Passed. While `3HD` was playing, tapping the bottom toolbar star added the favourite: both star icons filled gold and the “Added to favorites” pill appeared. Tapping the bottom star again removed it (outlined star, “Add to favorites” content description). The test favourite was removed before cleanup. | [Quick favourite active](mi5/player-favorite-quick-2.53.png) |
| Mute toggle (2.55) | Passed. Tapping the bottom VolumeUp icon while `3HD` played switched it to an accent-tinted VolumeOff icon and changed its content description to “Unmute audio”. Tapping again restored the VolumeUp icon and “Mute audio” label. The player was left unmuted. | [Muted toolbar](mi5/player-muted-2.55.png) |
| Channel options popup (2.54) | Passed. Opening ⋮ on `103 Like FM` showed the redesigned popup: a top-right **X** (`Close channel options`) and a wide bottom **Close** button, with the hint “Close or BACK closes”. Tapping the bottom Close dismissed the popup to the Thailand guide (191 channels, Favorites 0). Reopening and tapping the top-right X also dismissed it. | [Popup with Close buttons](mi5/channel-menu-close-2.54.png) |
| TV / Radio filter (2.56) | Passed. With Thailand active, the new chip row read **All types (191)**, **TV (155)**, **Radio (36)**. Tapping **Radio** switched the heading to **Radio channels** and listed **36 channels** (e.g. `103 Like FM`, `Cool Farenheit`, `Smooth FM 105.5`); tapping **TV** showed **TV channels** with **155 channels**; tapping **All types** restored **All channels · 191 channels**. | [Radio filter](mi5/filter-radio-2.56.png) |
| Real audio visualizer — permission (2.58) | Passed. With `RECORD_AUDIO` denied, playing `Cool Farenheit` showed **AUDIO ACCESS NEEDED · Tap to allow live Wave / EQ** and no fake animation. Tapping the stage opened the Android prompt “Allow PowerTV to record audio?”; tapping **While using the app** granted it (`RECORD_AUDIO: granted=true`) and started the real Wave. The permission is requested only on tap for audio-only stations. | [Audio access needed](mi5/audio-access-needed-2.58.png) |
| Real audio visualizer — Wave (2.58) | Passed. `Cool Farenheit` played with the **WAVE · Tap to switch** label and a live oscilloscope trace from the actual ExoPlayer audio session. Two captures 450 ms apart differed. | [Real waveform](mi5/audio-wave-2.58.png) |
| Real audio visualizer — EQ / None (2.58) | Passed. Tapping the stage once switched Wave → **EQ · Tap to switch** with 28 live FFT bars (two captures 450 ms apart differed); the next tap showed **Visualization off · Tap to switch** with no Wave/EQ drawing; the next tap returned to Wave. The hint reads “Tap: Wave / EQ / Off”. | [Real EQ](mi5/audio-eq-2.58.png), [None](mi5/audio-none-2.58.png) |
| YouTube-only fallback | Passed. `Euronews Albania` opened in the WebView embed; logcat showed Chromium audio focus and an `AudioPlaybackConfiguration ... state:started` entry for PowerTV. Hardware BACK returned to the guide and stopped audio. The secure/DRM-protected video surface makes `screencap` black, so no useful screenshot exists for this case. | — |
| D-pad on guide | Passed. Injected D-pad keys moved the focus ring from the search bar to category chips, then cards; the ring was visible on the focused card. Focusing the search bar did not open the keyboard until activated. | [D-pad focus on card](mi5/dpad-card-focus.png) |
| Startup location: permission prompt | Passed. After `pm clear` + revoking approximate location, the first launch showed “Allow PowerTV to access this device’s approximate location?”. Tapping **While using the app** granted the permission and the app proceeded to detect Thailand. | [Permission prompt](mi5/location-permission-prompt.png) |
| Startup location: no favourites | Passed. With approximate location granted, no favourites and the tablet located in Thailand, the app opened with the 🇹🇭 **Thailand** country filter and **191 channels**. | [Thailand filter](mi5/location-country-th.png) |
| Startup location: favourites exist | Passed. Added one favourite, force-stopped and relaunched: location was **not** used, the guide opened with **All countries**, **All (44614)** and **Favorites (1)**. Removing the favourite and restarting applied **Thailand (191)** again. | — |
| Splash screen (2.73) | **Passed.** Before the fix, a cold launch of 2.72 on the 1600x2560 portrait tablet showed app_icon (a full-bleed 256/512 px square bitmap) stretched to the 288dp splash canvas; Android 13's 192dp central mask clipped the bottom of the image so only the top of the **PowerTV** wordmark was visible. After installing 2.73, a cold launch from Home showed the complete circular badge: outer teal rings, TV outline with play triangle/antenna/stand and the full **PowerTV** wordmark, all centred with clear margin inside the visible circle. The new drawable is `drawable-nodpi/splash_icon.png` (864x864, transparent outside the 192dp safe circle), generated from the 512px app_icon at 600/864 scale; the launcher icon is unchanged. | [Before - wordmark cropped](mi5/splash-cropped-before-2.73.png), [After - complete splash](mi5/splash-fixed-2.73.png) |
| PowerPOS signup link (2.74) | **UI tests passed; device install pending.** The smoke and 892x412dp phone-landscape Robolectric tests assert **Try PowerPOS - sign up by email**; the test screenshot shows it centred directly below the pager with five first-row channel cards still fully visible. Tapping calls the Compose UriHandler with `https://powerplayx.com/PowerPOS/`. Host check: that URL returns HTTP 200 at /PowerPOS/login.php and includes **Create your demo shop**, which offers signup.php (HTTP 200) asking for email + password. The local powerplayx.com homepage PowerPOS card now links to the same URL with bilingual **Try PowerPOS - sign up by email** text. | [Phone landscape with PowerPOS link](mi5/powerpos-link-phone-2.74.png) |
| Install 2.75 (Mi Pad) | Pending on the Mi Pad. 2.75 was built, packaged, linted and tested; 2.75 was installed and fully tested on a HONOR Magic 7 Pro instead ([report](honor-magic7-pro-device-test.md)). The installed Mi Pad build remains 2.73. | - |
| YouTube Clip and playlist stream URLs (2.75; video fixed in 2.80) | PlaybackResolverTest (11 cases) verifies playlist, video+list and Clip planning; host and live resolver checks passed (42 tests, lint 0 errors). **Correction:** the first 2.75 test on the HONOR was audio-only (the iframe became 0 px tall); 2.75 initially passed only the resolver/UI/audio checks. **2.80 re-test on the same HONOR passed with visible video:** the Clip frame showed at 0:03/4:18 and paused at 15.0 s; the playlist artwork/video was visible. Full evidence: [2.80 HONOR report](honor-magic7-pro-device-test.md). | [Visible Clip frame](honor-magic7-pro/youtube-clip-visible-2.80.png), [visible playlist](honor-magic7-pro/youtube-playlist-visible-2.80.png), [DOM measurements](honor-magic7-pro/youtube-video-dom-2.80.txt) |
| YouTube thumbnail as channel image (2.81) | **Passed on HONOR Magic 7 Pro; Mi Pad pending.** Two temporary channels with blank logos (`YT Thumb Clip`, `YT Thumb Playlist`) showed the guitar-video thumbnail and first-video playlist artwork automatically in the guide; both were then deleted and the guide returned to 44,615 channels. New JVM tests cover immediate video thumbnails, playlist/clip deferral and oEmbed thumbnail parsing (44 tests total, 40 pure JVM; lint 0 errors). | [Thumbnail guide](honor-magic7-pro/youtube-thumbnails-guide-2.81.png) |
| YouTube icon filter (2.82) | **Passed on HONOR Magic 7 Pro; Mi Pad pending.** The new icon-only YouTube badge sits after TV / Radio / Favorite and turns red when selected. With the existing `yt pa` search, it matched the user's `yt palmmy` YouTube Mix channel; the heading showed **YouTube channels · 1 channels** and the card loaded the first-video thumbnail via the `&playnext=1` page fallback. Toggling the badge off restored **All channels** and kept the search; no channels were changed. Seed filter count is 4,329 of 44,614 rows. Full suite 46 tests, 42 pure JVM; lint 0 errors, 19 warnings. | [YouTube filter guide](honor-magic7-pro/youtube-filter-guide-2.82.png), [phone landscape](mi5/youtube-filter-phone-2.82.png) |
| Primary URL playback precedence (2.83) | **Found on HONOR X7 in 2.82; passed on the same X7 in 2.83. Mi Pad pending.** The X7's `13 Siam Thai` had an editable `youtu.be` URL while its old seed HLS remained in hidden `stream_urls`; 2.82's filter matched it as YouTube but playback chose direct ExoPlayer and spun. In 2.83, without another channel edit, it opened the YouTube embed with visible video and `0:00 / 26:55` controls. A primary YouTube URL now excludes stale hidden direct attempts, and saving a changed URL clears the imported direct/YouTube fallback lists while metadata-only edits preserve them. Regression tests added for video and Clip primary URLs and repository URL-edit cleanup. Full suite 47 tests, 43 pure JVM; lint 0 errors, 19 warnings. | [2.82 spinner](honor-x7/13-siam-thai-direct-spinner-2.82.png), [2.83 YouTube video](honor-x7/13-siam-thai-youtube-2.83.png), [X7 report](honor-x7-device-test.md) |
| Left-middle back icon (2.84) | **Passed on HONOR X7; Mi Pad pending.** In landscape, while both a direct Amarin channel and full-screen YouTube `Banyan Food Market` played with their controls auto-hidden, the new round arrow stayed at the left-middle edge (accessibility label `Back to channel selection`). Tapping it returned to the guide from both players and preserved the existing **YouTube channels · 27 channels** filter. The smoke test now opens a YouTube player, asserts the button and returns to the guide. Full suite 47 tests (43 pure JVM); lint 0 errors, 19 warnings. | [YouTube player with arrow](honor-x7/player-side-back-youtube-2.84.png), [direct player with arrow](honor-x7/player-side-back-direct-2.84.png), [Robolectric player](mi5/player-side-back-phone-2.84.png) |
| Shared auto-hide and mouse/touch wake-up (2.85) | **Passed on HONOR X7; Mi Pad pending.** In landscape YouTube and direct playback, after 8 s idle the **Back to guide** and **Back to channel selection** nodes both disappeared with the toolbar (0 back nodes). Mouse-wheel activity on the X7 restored toolbar, footer and both arrows; touch restored them too. A tap toggled the direct-player toolbar as before. The YouTube filter remained selected at **27 channels**. On the host, the smoke test advances past the auto-hide delay, verifies the arrow is gone, then dispatches both a mouse-source generic motion and an actual `ACTION_HOVER_MOVE` through the WebView and verifies both restore it. Android's input shell cannot inject `HOVER_MOVE`, so the pure hover path was verified on the host. Full suite 47 tests (43 pure JVM); lint 0 errors, 19 warnings. | [Hidden YouTube controls](honor-x7/player-controls-hidden-youtube-2.85.png), [mouse wake](honor-x7/player-mouse-wake-youtube-2.85.png), [touch wake](honor-x7/player-touch-wake-youtube-2.85.png), [hidden direct](honor-x7/player-controls-hidden-direct-2.85.png), [Robolectric](mi5/player-controls-wake-phone-2.85.png) |
| Single player back arrow (2.86) | **Passed on HONOR Magic 7 Pro and HONOR X7; Mi Pad pending.** 2.86 removed the duplicate top-left `Back to guide` button from the normal player header. On Magic 7 Pro (installed over 2.85, `yt palmmy` and `yt pa` preserved) the only back node was `Back to channel selection` at [100,597][188,685] and no player `Back to guide` node existed; the arrow returned to **All channels · 1 channels**. On X7 (installed over 2.85) the playing YouTube `Soi Green Mango` channel likewise showed only `Back to channel selection` at [43,382][81,420]; the arrow returned to the guide with the YouTube filter selected at **27 channels**. No channel or search data was changed. The direct-mode **Select channel** button and the error-panel **Back to guide** button remain; the smoke test asserts the removed top-left node is absent and still clicks the error panel's Back button. Full suite 47 tests (43 pure JVM); lint 0 errors, 19 warnings. | [Magic 7 Pro](honor-magic7-pro/player-single-back-2.86.png), [HONOR X7](honor-x7/player-single-back-2.86.png), [Robolectric](mi5/player-single-back-phone-2.86.png) |
| Screen recording with sound (2.87) | **Passed on HONOR Magic 7 Pro; X7 prompt verified; Mi Pad pending.** The user's Magic clip had only a `vide` track because `RECORD_AUDIO` was denied and the app had never requested it. 2.87 now asks for microphone permission before Android's screen-capture prompt, explains and aborts if denied, and fails cleanly rather than saving video-only if AAC capture cannot start. On Android 14+ it requests full-display capture; on Magic Android 17 the prompt preselected **Entire screen** and disabled **A single app** for PowerTV (the old default opened a single-app picker that did not list PowerTV). On the X7 Android 15 the prompt preselected Entire screen and was cancelled without creating a file. A final 2.87 Magic recording of `yt palmmy` contained `vide` + `soun` and decoded as 14.443 s of stereo AAC at 44.1 kHz with peak -4.89 dBFS and RMS -18.5 dBFS. Test clips were removed and the user's original silent clip preserved. Full suite 47 tests (43 pure JVM); lint 0 errors, 19 warnings. | [Audio analysis](honor-magic7-pro/recording-audio-analysis-2.87.txt), [microphone prompt](honor-magic7-pro/recording-mic-permission-2.87.png), [full-display prompt](honor-magic7-pro/recording-full-display-prompt-2.87.png), [X7 prompt](honor-x7/recording-full-display-prompt-2.87.png) |
| Guide PowerPOS button removed (2.88) | **Passed on HONOR Magic 7 Pro; X7 installed, UI check blocked by lock screen; Mi Pad pending.** Removed the **Try PowerPOS — sign up by email** row below the guide pager, along with its `uriHandler` and `POWER_POS_URL` constant. The guide footer now ends at the previous/next pager. The smoke and 892x412dp phone-landscape tests now assert that the text does not exist. On Magic 7 Pro, 2.88 installed over 2.87 with app data preserved (installed hash `fd3ddad3…`) and the guide showed its current YouTube filter selected with 28 channels, unchanged cards/thumbnails and 0 `Try PowerPOS` nodes. The X7 also installed 2.88 with data preserved, but its lock screen blocked the guide UI recheck. Full suite 47 tests (43 pure JVM); lint 0 errors, 19 warnings. | [Magic guide footer](honor-magic7-pro/guide-without-powerpos-2.88.png), [Robolectric phone landscape](mi5/guide-without-powerpos-phone-2.88.png) |
| Guide filter order and YouTube D-pad entry (2.91) | **Passed on Xiaomi Pad 5, TCL Android TV and HONOR X7.** On the Mi Pad's roomy guide, the icon-only filters appear **TV, Radio, YouTube, Favorite** from left to right (left edges 82, 199, 316 and 433 px on the 2560×1600 display). 2.91 installed over 2.90 with data preserved and installed hash `341bd66c…`; the saved Thailand country filter, blank search, All channels and **191 channels** remained, with the FUEL TV favorite intact. On the X7 compact layout the order matched, and the moved YouTube badge toggled 14 channels to 2 and back. On TCL, a single D-pad Down entered the YouTube toolbar with the ring on Select channel, Up returned the key to YouTube, Right twice plus OK muted/unmuted, and Left twice plus OK on Select channel returned to the guide. Full suite 47 tests (43 pure JVM), lint 0 errors, 25 warnings. | [Mi Pad filter order](mi5/guide-filter-order-2.91.png), [X7 order](honor-x7/guide-filter-order-2.91.png), [TCL report](tcl-android-tv-device-test.md) |
| Adaptive launcher icon (2.90) | **Passed on HONOR X7 (Android 15) and Xiaomi Pad 5 (Android 13); installed on HONOR Magic 7 Pro (locked, icon not visually checked).** The launcher now uses an adaptive background/foreground icon on Android 8+ and mipmaps on Android 6–7. On the X7's Launcher3 app drawer, the PowerTV tile matched neighboring app icons with the larger TV/play mark filling it; on the Mi Pad 5 second home page, the adaptive icon likewise rendered at normal tile size. 2.90 installed over the final 2.89 build with data preserved; installed hash `a9cc2e38…`; the X7 guide remained Favorites + TV, 25 channels, blank search, and the Mi Pad launched to its saved FUEL TV player with the five-icon toolbar and favorite intact. Full build 47 tests (43 pure JVM), lint 0 errors, 25 warnings. | [X7 launcher icon](honor-x7/launcher-icon-2.90.png), [Mi Pad launcher icon](mi5/launcher-icon-2.90.png), [Mi Pad player](mi5/player-after-icon-2.90.png), [masked icon preview](../screenshots/launcher-icon-2.90-circle.png), [X7 report](honor-x7-device-test.md) |
| Unified YouTube toolbar and mute (2.89) | **Passed on HONOR Magic 7 Pro (earlier 2.89 build), HONOR X7 (earlier and final 2.89 builds), and TCL Android TV (final 2.89 build); Mi Pad pending.** Direct and YouTube playback now show the same five-icon toolbar: Select channel, Favorite, Mute, Capture and Record. The left-middle and top-left back arrows are removed (0 back-arrow nodes); Select channel and system BACK return to the guide. The YouTube Mute button sends mute/unMute commands to the iframe and keeps the saved mute preference. On Magic 7 Pro, a 10.194-second recording of YouTube music proved audio before mute (~-20 dBFS), five consecutive 0.5-second windows of exact digital silence during mute, and audio returning after unmute; Favorite toggled and was restored; Select channel returned to the guide with search `ไม่`, YouTube filter and 1 channel preserved. On X7, the five icons were present, Favorite toggled/restored, and Select channel returned to the guide with search `piano`, YouTube filter and 3 channels preserved. The X7 mute test recording was near-silent throughout and inconclusive for audio levels; it was removed, while mute was verified on Magic 7 Pro. On TCL Android TV, the final APK (`2e9d3b75…`) installed over 2.71 with data preserved. The YouTube player showed the same five icons with 0 old back-arrow nodes. MENU/INFO opened the PowerTV toolbar with a ring on Select channel; D-pad Right moved to Favorite and OK added/removed the favorite, Right moved to Mute and OK unmuted/muted it, and Left twice plus OK on Select channel returned to the guide. The TV's `7on` search, All channels filter, 3 channels, favorite state and mute preference were restored. See the [TCL test report](tcl-android-tv-device-test.md). The final 2.89 APK was later installed over the earlier build on HONOR X7 via wireless ADB with data preserved. Direct PPTV 36 and YouTube ABC 13 Houston both showed the five icons with 0 old back arrows; MENU/INFO opened the ring on Select channel, remote Favorite and Mute toggles worked, and Select channel returned to the guide with search `abc`, YouTube filter and 8 channels. The X7 guide was restored to Favorites + TV, 25 channels, blank search; favorite and mute states were restored and no recordings were made. Full suite 47 tests (43 pure JVM); lint 0 errors, 19 warnings. | [X7 remote Select](honor-x7/unified-toolbar-remote-select-2.89.png), [X7 remote Mute](honor-x7/unified-toolbar-remote-mute-2.89.png), [TCL remote on Select channel](tcl-android-tv/unified-toolbar-remote-select-2.89.png), [TCL remote on Favorite](tcl-android-tv/unified-toolbar-remote-favorite-2.89.png), [TCL Mute](tcl-android-tv/unified-toolbar-remote-mute-2.89.png), [Magic toolbar](honor-magic7-pro/unified-toolbar-2.89.png), [X7 toolbar](honor-x7/unified-toolbar-2.89.png), [mute audio analysis](honor-magic7-pro/youtube-mute-audio-analysis-2.89.txt), [Robolectric](mi5/unified-toolbar-phone-2.89.png) |
| Safety cleanup | The final 2.73 APK was removed from Download and temporary package-verifier settings were restored to unset. App data was preserved from the CH7on test; PowerTV is left on the saved CH7on player with location/audio permissions granted. Temporary accelerometer_rotation/user_rotation lock (1/0) was restored to automatic/0. | [CH7on after Try again](mi5/ch7on-after-retry-2.72.png) |
| Silent reconnection - CH7on (2.72) | **Passed.** Opened CH7on from the Thailand guide and confirmed live channel-7 HD video with the `LIVE` bug. A temporary invalid Private DNS entry forced ExoPlayer **error code 2001** while keeping ADB connected. Log: `silent reconnect round=1 waitMs=1000`; the tablet screen during retry was a black player with only the buffering spinner and **no error panel / no error_like_nodes**. After DNS was restored, CH7on returned to live video without pressing anything. A sustained DNS outage produced rounds **1-6** with waitMs **1000, 2000, 4000, 8000, 15000, 30000**; only after round 6 did the app show **Playback unavailable** ("This stream could not be reached. Check the connection or try another channel.") with **Try again** / **Back to guide**. After restoring DNS, tapping **Try again** resumed live video. DNS (`private_dns_mode`/`private_dns_specifier`), HTTP proxy and package-verifier settings were returned to `null`. | [CH7on playing](mi5/ch7on-playback-2.72.png), [only spinner while reconnecting](mi5/ch7on-reconnecting-2.72.png), [live again after silent reconnect](mi5/ch7on-reconnected-2.72.png), [real error after retries](mi5/ch7on-error-after-retries-2.72.png), [after Try again](mi5/ch7on-after-retry-2.72.png), [retry log](mi5/ch7on-reconnect-log-2.72.txt) |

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
11. In 2.57 audio-only channels gained a visualizer stage in place of an empty
    `PlayerView`. `Channel.isAudioOnly` uses the same radio classification as
    the TV/Radio chips. (Its decorative animation was replaced in 2.58.)
12. In 2.58 the stage uses the real audio output: `AudioManager.generateAudioSessionId`
    is assigned to ExoPlayer, and Android `Visualizer` supplies waveform bytes
    and FFT data. `AudioVisualizerMath` converts them into a 512-sample trace
    and 28 log-spaced auto-gained bars. Tap cycles Wave → EQ → None → Wave;
    Android requires `RECORD_AUDIO` for `Visualizer`, so the stage asks before
    opening the prompt. No audio is recorded, stored or uploaded.
13. In 2.59 the Previous channel and Next channel icon buttons were removed
    from the player bottom toolbar. The row now contains Select channel,
    Favourite and Mute only. D-pad Down still focuses Select channel, and the
    hardware CH+/CH− key handling still zaps through the current guide list.
14. In 2.60 `closePlayer()` records the just-played channel in
    `guideFocusChannelId`; both Select channel and BACK use this path.
    `HomeScreen` scrolls the LazyGrid to that card, suppresses the stale
    scroll-to-top effect, and requests focus on it. If CH+/CH− zapping moved
    beyond the loaded pages, it loads up to eight more pages to find the card.
15. In 2.61 the guide view is saved in `power_tv_state` SharedPreferences:
    search query, category, country, TV/Radio type, Favorites-only and sort.
    `initialize()` restores it before the first page query. A non-default
    restored filter skips startup location so the same results return; a saved
    sort alone still allows location. The last played channel id is saved on
    open and on a successful CH+/CH− zap, then reopened once per cold start
    (missing/deleted channels are forgotten). If location runs while the
    auto-played channel is open, the country filter is still allowed to apply
    behind it.
16. In 2.62 `MainViewModel.PAGE_SIZE` changed from 60 to **100**. The initial
    reload loads 100 channels at offset 0 and every automatic next-page batch
    appends another 100 using `offset = state.channels.size`. The real
    `MainActivitySmokeTest` asserts the initial loaded page contains 100.
17. In 2.63 the audio stage has separate mode palettes: Wave stays cyan/mint
    (`PowerAccent` trace, glow and label); EQ uses amber/gold bars (cream →
    `PowerGold` → amber), amber reflection, orange/gold glow, gold status/mode
    label and logo ring. The final APK was installed on the Mi 5 tablet and both
    modes were captured while `Cool Farenheit` played.
18. In 2.64 `PlayerScreen` stores the mute flag and selected WAVE/EQ/NONE
    visualizer mode in the local `power_tv_player` SharedPreferences whenever
    they change. `PlayerContent` initializes from those values, so the config
    survives leaving the player, closing the app, a force-stop and a cold start
    (including the auto-played last channel). Favorites remain in the local
    SQLite `favorites` table and the search/guide view remains in
    `power_tv_state`; nothing is uploaded.
19. In 2.65 category selection moved from a `LazyRow` chip strip to the
    searchable Category `PickerDialog`: All categories, Favorites and every
    category with live counts. Picking a category clears Favorites-only;
    picking Favorites clears the category, so the dropdown behaves as a
    single-select filter. `selectCategory`/`selectFavorites` still persist the
    guide view. The guide now uses compact chrome when width < 900 dp or
    height < 520 dp: logo + compact Search/Add, one horizontally scrollable
    row of Category / Type / Country / Sort dropdowns, no chip rows. The
    1280×800 dp tablet keeps the full header and type chips.
    `MainActivityPhoneLandscapeTest` runs 892×412 dp and asserts five channel
    cards plus the compact controls are visible without scrolling.
20. In 2.66 Favorites was removed from the category picker; the category
    dropdown now lists only All categories plus category rows with counts.
    TV, Radio and Favorite are separate icon-only `GuideIconButton`s
    (accessible names "TV channels", "Radio channels", "Favorite channels",
    toggleable state). TV and Radio are mutually exclusive and tapping the
    active one clears it; Favorite calls `toggleFavorites` independently and
    can combine with category/type. `selectCategory` / `selectAllCategories`
    no longer clear favoritesOnly. Roomy layouts put the three icons in a row
    after the search/filter row; compact layouts put them first in the same
    horizontal filter row. Phone-landscape first-row channel visibility is
    unchanged.
21. In 2.67 the player toolbar has a camera **Capture TV screen** button.
    `captureCurrentScreen()` hides the overlay, waits for a frame, then uses
    PixelCopy on the PlayerView's SurfaceView (or the window for WebView /
    audio visualizer stages) and downscales the result to 960 px wide. The
    resulting preview opens `CapturedImageDialog`, which asks before use.
    **Use as image** calls `MainViewModel.useCapturedChannelImage` ->
    `ChannelRepository.saveCapturedChannelImage`: a JPEG is written under
    `files/local-captures/` and the channel's `logo` becomes
    `local-captures/<hash>-<time>.jpg` with `logo_remote` cleared. `LogoUrl`
    resolves that local-only path for ChannelCard, PlayerScreen's header and
    AudioOnlyVisualizer; old captures for the same channel are deleted, and
    capture requires Android 8.0+ (PixelCopy gate). The test confirmed the
    preview is the actual video frame and the captured card image survives
    restart; app data was cleared afterwards.
22. In 2.68 a red filled-dot **Record TV screen** button joins the bottom
    toolbar. `MediaProjectionManager.createScreenCaptureIntent()` asks for
    consent, then `ScreenRecordingController` starts the foreground
    `ScreenRecordingService` (mediaProjection type, notification channel,
    declared `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PROJECTION`).
    `ScreenRecorder` mirrors the display into an H.264 MediaCodec input
    surface capped at 1280 px wide (30 fps / 5 Mbps), captures app playback
    audio via `AudioPlaybackCaptureConfiguration` + AAC when RECORD_AUDIO is
    granted, muxes through MediaMuxer to a pending MediaStore video in
    `DCIM/PowerTV`, then clears IS_PENDING. Video PTS from the Surface are
    offset from system uptime, so the recorder subtracts the first video PTS
    before muxing (this made both mdhd durations and mvhd match ~7.6 s).
    While `isRecording` the UI shows a blinking red dot at top-right; BACK
    stops and consumes the first press while staying in the player; leaving
    the player / backgrounding also stops and finalizes. Requires Android 10+.
23. In 2.69 `HomeScreen` installs a `BackHandler(enabled = dialog == null)`
    that opens the new `HomeDialog.Exit` ConfirmDialog instead of allowing the
    system BACK to finish the activity. **Cancel**, BACK or outside tap
    dismisses it; **Exit** calls the host Activity.finish(). PlayerScreen and
    ChannelEditorScreen keep their own higher-priority back behavior
    (recording-stop, guide return, discard guard). `MainActivitySmokeTest`
    now presses BACK at the end of its guide workflow, asserts the exit title
    and taps Cancel to verify the app remains open.
24. In 2.70 `ChannelFilter.initial` adds an optional first-character
    predicate. `ChannelFilterSql.where` matches
    `UPPER(SUBSTR(TRIM(c.name), 1, 1)) = ?` for A–Z (case-insensitive by
    upper-casing the first char) and `NOT BETWEEN 'A' AND 'Z'` for `#`
    (digits, symbols and non-ASCII initials). The new **All letters**
    `HomeDialog.Initial` PickerDialog has A–Z, `#` and All letters rows and is
    in both roomy/compact filter rows. `selectInitial` persists
    `filter_initial` in `power_tv_state` and reloads the first 100-row page;
    the rest of the view (search, category, type, country, favorites) still
    combines normally. Phone landscape remains 892×412 dp with five cards.
25. In 2.71 `MainUiState` replaces infinite-scroll `hasMore`/`loadingMore`
    with `page`, `pageCount`, `hasPrevious`, `hasNext` and `pageLoading`.
    `reload()` always resets to page 0 and loads `LIMIT 100 OFFSET 0`;
    `nextPage`/`previousPage` call `loadGuidePage()` which loads exactly one
    `PAGE_SIZE=100` offset page and replaces `channels` (never appends), bumps
    `filterRevision` for scroll-to-top, and updates the pager label.
    `HomeScreen` no longer has a near-bottom auto-load `LaunchedEffect` or a
    loading-more grid item; a bottom pager row shows Previous/Next arrows and
    "Page X of N • 100 channels per page" (compact/narrow variant uses
    "X / N • 100 / page"). On return from the player, `revealGuideChannel`
    uses `ChannelRepository.indexOfChannelInFilter` (sorted-rank count before
    the channel) to load the page containing the played channel, then
    HomeScreen scrolls/focuses it. Smoke and phone-landscape tests assert the
    pager and 100-channel pages; three device screenshots captured.
26. In 2.72 `PlayerScreen` now handles ExoPlayer errors with a bounded silent
    reconnection loop. Existing direct-stream URL fallback runs first (still
    silent); once all URLs and the optional YouTube fallback are exhausted,
    transient errors (`PlaybackRetryPolicy`, Media3 network/HTTP/IO/live-window/
    manifest-parse/unknown/remote/timeout codes, plus live-ended streams) wait
    **1, 2, 4, 8, 15, 30 s** and recreate/re-prepare the player on the same
    stream without setting `errorMessage`. Only after all six retries are
    exhausted is the error panel populated. A successfully playing stream
    resets the retry budget after 3 s; Retry and channel changes reset it too.
    Permanent decoder/format and non-live ended errors still surface at once.
    the retry-policy case in `PlaybackResolverTest` adds the 40th test (pure
    JVM); diagnostics use
    the `PowerTVPlayback` logcat tag. Mi Pad 5 verification on 2026-12-28:
    2.72 installed (hash matched); CH7on played; a temporary invalid Private
    DNS fault produced error 2001, round 1 reconnected silently after DNS was
    restored (spinner-only screen), and a sustained fault logged rounds 1-6
    at 1000/2000/4000/8000/15000/30000 ms before showing Playback unavailable;
    tapping Try again after DNS restore resumed live video.
27. In 2.73 `values-v31/themes.xml` points `windowSplashScreenAnimatedIcon`
    at a dedicated `@drawable/splash_icon` instead of `@drawable/app_icon`.
    Android 12+ lays the splash icon out on a 288dp canvas but exposes only
    the central 192dp circle; the old full-bleed 256/512 px launcher bitmap
    therefore showed only the center ring/TV and clipped the bottom PowerTV
    wordmark. `tools/generate_assets.py` now has `make_splash_icon()` which
    places the 512 px icon at 600/864 of an 864 px RGBA canvas and applies a
    centered 288 px-radius circular alpha mask (the 192dp safe circle).
    All rings, TV mark and the complete wordmark fit inside the mask. The
    launcher icon and manifest were not changed. Mi Pad 5 Android 13 portrait
    capture (1600x2560) before/after confirms the wordmark is no longer cut.
28. In 2.74 `HomeScreen` adds a D-pad-focusable compact `ActionButton`
    labelled **Try PowerPOS - sign up by email** directly below the pager in
    every layout. It uses Compose `LocalUriHandler.openUri` with
    `https://powerplayx.com/PowerPOS/`; the live URL leads to the PowerPOS
    sign-in page and its **Create your demo shop** / `signup.php` email form.
    Both the smoke and 892x412dp phone-landscape tests assert the button is
    displayed; the phone screenshot shows five first-row cards still visible.
    The powerplayx.com homepage PowerPOS card now links to that URL with
    `pos.try` in Thai/English. `build-number.txt` = 24, version 2.74
    (versionCode 274). 40 tests pass, lint 0 errors. 2.74 was not installed on
    the tablet because ADB dropped during the task; last installed = 2.73.
29. In 2.75 `PlaybackPlan` gains `youtubeClips`; `PlaybackResolver.plan`
    routes Clip links there (via `YouTubeClipResolver.link`) while keeping
    direct HLS attempts unchanged. Playlist/watch-with-list links build
    nocookie embeds: `embed/videoseries?list=...` for playlists or
    `embed/<video>?list=...` for a video in a list; music.youtube.com and
    youtu.be-with-list work too. `YouTubeClipResolver.parsePage` reads
    `externalVideoId` (or `currentVideoEndpoint.watchEndpoint.videoId`) and
    `clipConfig.startTimeMs/endTimeMs` from the clip page; `resolve` fetches
    `youtube.com/clip/<id>?hl=en`, builds an embed with `start`/`end` seconds,
    with 15 s connect/read timeouts. `PlayerScreen` resolves the clip on
    Dispatchers.IO, shows a spinner during lookup, loads the timed embed in the
    existing WebView, and retries via Try again (`ytReload`). The editor help
    text now mentions Clips and playlists. PlaybackResolverTest adds two cases
    (42 tests total; 38 pure JVM); live host parsing of a real Clip URL passed;
    the embed and playlist embed URLs returned HTTP 200. The first on-device
    2.75 check on a HONOR Magic 7 Pro showed audio only; see item 30 and
    [that report](honor-magic7-pro-device-test.md) for the 2.80 visible-video
    fix and pass. Mi Pad install remains pending because the tablet was offline.
30. In 2.80 `PlayerScreen` fixes YouTube video that was black/audio-only on the
    HONOR Magic 7 Pro (Android 17, WebView 159). During the 2.76-2.79 attempts,
    DevTools showed the wrapper's `html`/`body`/`vh` CSS gave
    `iframe.getBoundingClientRect().height = 0` even while the `<video>`
    decoded frames. The WebView HTML now sizes the
    iframe from `window.innerWidth` / `innerHeight` in explicit device pixels:
    16:9 centred in portrait, full height in landscape, with a resize handler.
    Measured 365x205 CSS px at 3.5 DPR (1280x720 physical, y 1043-1760);
    `videoWidth=1280`, `videoHeight=720`, `currentTime=11.61 s`, paused false,
    readyState 4. The clip stopped at `currentTime=15.000612 s` on a 257.241 s
    source. Hardware-layer enforcement remains in factory/update/onPageFinished
    with `WebChromeClient` protected-media grant and explicit manifest hardware
    acceleration. The temporary debugging hook was removed from the shipped
    2.80 APK. Final screenshots show visible guitar video (0:03 / 4:18) and
    visible playlist artwork. All three temporary channels were deleted and the
    guide restored to 44,615 channels; app data otherwise preserved.
31. In 2.81 `YouTubeThumbnailResolver` derives channel images from YouTube stream URLs when no explicit logo exists. Plain video/Shorts/live/embed/youtu.be links return `https://i.ytimg.com/vi/<videoId>/hqdefault.jpg` immediately; playlist embeds use YouTube oEmbed's `thumbnail_url` (cached); Clip links reuse the resolved original video ID. `rememberChannelImageUrl` is used by ChannelCard, PlayerScreen header and AudioOnlyVisualizer; guide card thumbnails use ContentScale.Crop with no inset, explicit logos/captures keep Fit and take priority. Editor logo help text mentions the automatic fallback. Two new PlaybackResolverTest cases (44 tests total, 40 pure JVM; lint 0 errors). On HONOR Magic 7 Pro 2.81, Clip and playlist guide cards displayed real YouTube thumbnails; both temporary channels were deleted and guide restored to 44,615 channels. APK hash a174d754b834665d842d9ed7c928fb0f5cc609ba2911af3880279709d97bef02.
32. In 2.82 `ChannelFilter.youtubeOnly` (`filter_youtube_only`) adds an icon-only YouTube filter after TV / Radio / Favorite, with a custom `YouTubeBadgeIcon` in `YouTubeIcon.kt`. Selected state uses a red badge on a dark red background; it combines with search, media kind, favorites, category, letter and country filters, and the result heading shows `YouTube channels` or e.g. `News · YouTube`. `ChannelFilterSql` matches a YouTube host in `url` or `stream_urls`, or an imported `youtube_urls` entry only when no direct URL/stream URL exists; the seed catalogue yields 4,329 YouTube-primary channels (102 direct-first fallback rows excluded). `MainViewModel.toggleYouTube()` persists the selection and `ChannelFilter()` resets it. `YouTubeThumbnailResolver` now handles YouTube Mix (`RD...`) playlists: when oEmbed returns 404 it fetches the playlist page with `&playnext=1`, takes the first `videoId` and uses `https://i.ytimg.com/vi/<id>/hqdefault.jpg`; a bare `?list=` page has no video entries. Tests: ChannelFilterSqlTest 9, ChannelRepositoryTest 2, PlaybackResolverTest 14, plus smoke/landscape UI checks; full suite 46 tests, 42 pure JVM; lint 0 errors, 19 warnings. On HONOR Magic 7 Pro 2.82 (installed hash 0839abe4781e378e890fc162b1681f6cffe3f661821aa6407d5b5110a1ce150f, over 2.81), the existing search `yt pa` plus the YouTube icon showed `yt palmmy` (YouTube Mix RD playlist) with the heading `YouTube channels · 1 channels` and a real first-video thumbnail; toggling the icon off restored `All channels` and preserved the search and channel. Mi Pad install pending. Build number 32, versionName 2.82, versionCode 282.
33. In 2.83 `PlaybackResolver.plan` checks whether the editable `channel.url` is a YouTube video, Shorts, live, embed, playlist or Clip link. When it is, hidden `stream_urls` entries are only considered as YouTube embeds, so stale non-YouTube direct fallbacks cannot create a direct plan or override the user's selected YouTube source. A direct editable URL keeps its existing priority over YouTube fallbacks. `ChannelRepository.editableValues` also clears the hidden `stream_urls`, `youtube_url` and `youtube_urls` columns when the editable URL changes, while name/logo/metadata-only edits preserve them. `PlaybackResolverTest.primaryYouTubeUrlOverridesStaleHiddenDirectStreams` covers video and Clip primaries, and `ChannelRepositoryTest` asserts the URL-edit cleanup and metadata-edit preservation. Full suite 47 tests (43 pure JVM; PlaybackResolverTest 15), lint 0 errors, 19 warnings. On HONOR X7, PowerTV 2.74 was updated to 2.82 and then to 2.83 with app data preserved (final installed hash e72617fe0810decc0e3d63f925f5be4674bd10821cddef2fb98519c514bdd1ea). The X7's YouTube filter selected **YouTube channels · 28 channels** under its saved Thailand view and restored **All channels · 190 channels** when toggled off. Its `13 Siam Thai` row had an editable youtu.be URL plus the old imported HLS in `stream_urls`: on 2.82 the filter matched it but playback chose direct ExoPlayer and stayed on the spinner; on 2.83, without another edit, it opened the YouTube embed with controller `0:00 / 26:55` and visible video. No channels were added, removed or saved during the X7 test; the YouTube filter was left off. Mi Pad install pending. Build number 33, versionName 2.83, versionCode 283.
34. In 2.84 `PlayerScreen` adds a persistent round back-arrow `TvIconButton` at `Alignment.CenterStart`, 44 dp compact / 50 dp roomy, background `0xCC0A1825`, with a start-side `WindowInsets.safeDrawing` inset and 8/16 dp padding. It sits above the auto-hiding `PlayerControlsOverlay` in the player Box and is shown whenever `errorMessage == null`; its accessibility label is `Back to channel selection`. Tapping calls `viewModel.closePlayer()`, the same action used by **Back to guide** and **Select channel**, so it is available during both direct ExoPlayer and YouTube WebView playback even when the top-left header and bottom controls are hidden. `MainActivitySmokeTest` now opens a YouTube test channel, asserts the left-edge button, saves `04-player-side-back`, taps it and verifies return to **All channels**. Full suite 47 tests (43 pure JVM; this extends the existing smoke test), lint 0 errors, 19 warnings. On HONOR X7, 2.84 was installed over 2.83 with app data preserved and installed-base hash d998a235119c581415659bd151dac3bd40057480246c7d7fb4ecf43f2f46b370. In landscape (1340x800) the button's node was `Back to channel selection` at [43,382][81,420]; it stayed visible with controls auto-hidden in a direct Amarin player and full-screen YouTube Banyan Food Market, and tapping it returned to the guide from both while preserving the user's existing YouTube filter (checked, **YouTube channels · 27 channels**). No channel, search, favourite or filter data was changed by the test; the X7 was left on the guide with that filter still selected. Evidence: `docs/testing/honor-x7/player-side-back-youtube-2.84.png`, `player-side-back-direct-2.84.png`, and `docs/testing/mi5/player-side-back-phone-2.84.png`. Build number 34, versionName 2.84, versionCode 284. Mi Pad install pending.
35. In 2.85 the toolbar/footer overlay and the left-middle arrow share `controlsVisible`; the arrow is rendered only when `controlsVisible && errorMessage == null`. `wakeControls()` shows controls, increments a 250 ms-throttled `controlsActivityTick` and restarts the existing auto-hide delay (5.5 s direct / 6.5 s YouTube). Direct mode observes pointer Press/Move/Enter/Scroll via a second `pointerInput`, preserving tap-to-hide by remembering whether controls were visible at press. The YouTube WebView attaches touch, hover and generic-motion listeners that call `wakeControls()` and return `false`, so events are not consumed and YouTube's own controls keep working; the lint check for this observation-only touch listener is suppressed with `ClickableViewAccessibility`. Player-handled non-BACK hardware keys (MENU/INFO, media keys and direct-mode D-pad) also wake the controls; keys consumed by the YouTube WebView remain under YouTube's control. `MainActivitySmokeTest` advances the Compose clock 7 s, asserts the arrow is gone, restores it with a mouse-source generic-motion event on the WebView, hides again, restores it with an actual `ACTION_HOVER_MOVE` dispatched through the WebView, and taps the arrow to return to the guide. Full suite 47 tests (43 pure JVM), lint 0 errors, 19 warnings. On HONOR X7, 2.85 installed over 2.84 with app data preserved: versionName 2.85, versionCode 285, installed base hash cc8ff3807409bcca691b1cb92803ef0eeae066002f14e30ad847a4697076ec34. In 1340x800 landscape, both the Banyan Food Market YouTube player and direct 3HD player hid the toolbar, footer and both back arrows after 8 s idle (0 back nodes). A mouse-wheel event (`adb shell input mouse scroll 1000 400 --axis SCROLL,-1`) restored them, and touch at (1000,400) restored them after re-hiding. Direct player taps still toggled the toolbar. The user's YouTube filter stayed selected at 27 channels; it was temporarily toggled off to test direct 3HD and restored afterwards, with no channel or search data changed. Android's input shell rejects HOVER_MOVE as an unknown action, so the pure hover path was verified in Robolectric; mouse-wheel and touch wake-up were verified on the device. The X7 was left on the guide with the YouTube filter selected. Mi Pad install pending. Build number 35.
36. In 2.86 the duplicate top-left `Back to guide` `TvIconButton` was removed from `PlayerControlsOverlay`, along with its now-unused `onBack` parameter and call-site argument. The normal player header now starts with the channel image and name; the round left-middle `Back to channel selection` arrow is the only player back arrow. The direct-mode bottom **Select channel** button and the centered error-panel **Back to guide** button remain unchanged. `MainActivitySmokeTest` now asserts that the left-middle arrow is displayed and that no top-left `Back to guide` content-description exists in the YouTube player; its existing error-panel flow still clicks the text **Back to guide** and returns to the guide. The Robolectric player screenshot `docs/testing/mi5/player-single-back-phone-2.86.png` shows the new header. Full suite 47 tests (43 pure JVM), lint 0 errors, 19 warnings. On HONOR Magic 7 Pro, 2.86 installed over 2.85 with app data preserved and installed base hash 9101e71015af903b61d0728c0b868db8d35b31355b95bcad6c331bba05a734b4. `yt palmmy` and search `yt pa` were preserved; with the player controls visible the only back node was `Back to channel selection` at [100,597][188,685], no `Back to guide` player button existed, auto-hide still ran before a mouse-wheel wake, and tapping the left-middle arrow returned to **All channels · 1 channels**. On HONOR X7, 2.86 installed over 2.85 with app data preserved, the playing YouTube `Soi Green Mango` channel showed only `Back to channel selection` at [43,382][81,420], and the arrow returned to the guide with the YouTube filter selected at 27 channels and blank search. Neither device test changed channel or search data; 2.86 remained installed on both. Build number 36, versionName 2.86, versionCode 286. Mi Pad install pending.
37. In 2.87 the silent screen-recording failure was fixed. Root cause on HONOR Magic 7 Pro: `android.permission.RECORD_AUDIO` was denied, `toggleRecording()` launched only the MediaProjection screen-capture prompt without requesting audio permission, `ScreenRecorder.createAudioCapture()` returned null, and the recorder silently continued without an AAC track. The user's original `PowerTV_yt_palmmy_20261229_130106.mp4` contains only a `vide` handler. `PlayerScreen` now has a `recordAudioPermissionLauncher`; `toggleRecording()` checks `hasRecordAudioPermission(context)` and, when missing, requests `RECORD_AUDIO` before opening the screen prompt. Granting it continues directly to the capture prompt; denying it shows the warning that PowerTV did not start a silent recording. `launchScreenRecordingPrompt()` uses `MediaProjectionManager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())` on API 34+ and the no-arg intent below that, because Android 17's default single-app prompt opened a picker that listed only File Manager+ and YouTube, not PowerTV. `ScreenRecorder` now throws a clear audio-capture error and deletes the partial file if audio cannot start, rather than saving video-only. `MainActivitySmokeTest` denies `RECORD_AUDIO`, clicks Record TV screen, asserts the permission request and warning text. Full suite 47 tests (43 pure JVM), lint 0 errors, 19 warnings. On Magic 7 Pro, final 2.87 installed over 2.86 with app data preserved and installed base hash 8440db1c9aa54143c2287f8850c8a661a036859308e749856b69de687f072835. With `RECORD_AUDIO` revoked, tapping Record showed `Allow PowerTV to record audio?`; choosing While using the app led to the screen prompt. The final prompt preselected Entire screen and showed `A single app — Option disabled for "PowerTV"`; a later tap with permission already granted opened the screen prompt directly, and denying it left no service or file. FFmpeg decoding of the final 2.87 clip showed `vide` + `soun`, 14.443 s stereo AAC at 44.1 kHz, peak -4.89 dBFS and RMS -18.5 dBFS (diagnostic with permission granted: 20.132 s, peak -4.94, RMS -18.5). Test clips 130450, 131035 and 131436 were removed; the user's original 130106 clip was left untouched. The Magic was left on the guide with `yt pa` / All channels 1 preserved and microphone permission granted. On X7 Android 15, 2.87 installed over 2.86 with data preserved; `RECORD_AUDIO` was already granted, the capture prompt showed Entire screen preselected, and it was cancelled without a recording or new file. The X7's current search `yt pa` and YouTube filter (0 channels) were left unchanged. Build number 37, versionName 2.87, versionCode 287. Mi Pad install pending.
38. In 2.88 `HomeScreen` removed the guide footer `Row` containing the **Try PowerPOS — sign up by email** `ActionButton` below the pager. The unused `LocalUriHandler` import/`uriHandler` value and `POWER_POS_URL` constant were removed; the pager row is now the last guide footer content in both compact and roomy layouts. The website PowerPOS page/card is unchanged. `MainActivitySmokeTest` and `MainActivityPhoneLandscapeTest` now assert that the text `Try PowerPOS — sign up by email` does not exist (previously they asserted it was displayed). Full suite 47 tests (43 pure JVM), lint 0 errors, 19 warnings. On HONOR Magic 7 Pro, 2.88 installed over 2.87 with app data preserved and installed base hash fd3ddad3944b0e6dd6a0dad2dda080438a603bca78dcdde81f8c366af41bec13. Its guide was left with the current YouTube filter selected at 28 channels; the UI hierarchy contained 0 `Try PowerPOS` nodes and cards/thumbnails were unchanged. Evidence: `docs/testing/honor-magic7-pro/guide-without-powerpos-2.88.png` and `docs/testing/mi5/guide-without-powerpos-phone-2.88.png`. HONOR X7 2.88 installed over 2.87 with data preserved, but its lock screen/notification shade blocked the guide UI recheck; it was left untouched. Build number 38, versionName 2.88, versionCode 288. Mi Pad install pending.
39. In 2.89 `PlayerControlsOverlay` uses the same five-icon bottom toolbar in direct and YouTube modes: accent **Select channel**, **Favorite**, **Mute**, **Capture TV screen**, **Record TV screen**. `toggleMute()` no longer returns early for YouTube; it updates the shared `isMuted` state/preference and ExoPlayer volume, and the YouTube WebView receives `mute`/`unMute` commands. The wrapper adds `enablejsapi=1&origin=https://powerplayx.com` to the embed, defines `window.setPowerTvMuted`, applies the initial saved mute state, retries after iframe load, and receives updates from the Compose AndroidView update block and `onPageFinished`. The left-middle back-arrow overlay and its unused inset imports were removed; Select channel is now the player's back path in both modes (the error panel's centered Back to guide remains). `MainActivitySmokeTest` now verifies the YouTube toolbar's Select channel, Favorite count, Mute/Capture/Record icons, toggles Mute/Unmute, asserts both old back-arrow descriptions do not exist, uses Select channel to return, and still covers the error-panel Back to guide. Full suite 47 tests (43 pure JVM), lint 0 errors, 19 warnings. On HONOR Magic 7 Pro, 2.89 installed over 2.88 with app data preserved and installed base hash a187dd6b868c456c6b27a17c200e67e471b95890cea453ef195c854f9854ebea. A YouTube music player showed all five toolbar icons, 0 back-arrow nodes, both favorite stars toggling to Remove from favorites and back, and Select channel returning to the guide with search `ไม่`, the YouTube filter and 1 channel preserved. A 10.194-second recording (handlers vide+soun) had 0.5-second RMS windows −22.0, −20.6, −19.3, −19.9, −19.6, −18.3, −19.6, −21.9 dBFS, then five exact-silence windows while Mute was active, then −25.9, −20.2, −25.2, −26.1, −25.7, −24.4, −27.3, −28.3 dBFS after Unmute; the icon returned to Mute audio. The Magic test clip was removed after analysis. On HONOR X7, 2.89 installed over 2.88 with app data preserved and the same installed hash; the YouTube piano player showed Select channel, two favorite stars, Mute, Capture and Record in the unified toolbar with 0 back arrows, Favorite toggled/restored, and Select channel returned with search `piano`, YouTube filter and 3 channels preserved. The X7 mute-test recording had near-silent source audio even before mute and was inconclusive for audio-level proof; it was removed, and the user's existing 3HD recording was left untouched. Mute audio was verified on Magic 7 Pro. Build number 39, versionName 2.89, versionCode 289. Mi Pad install pending.

   Final 2.89 addendum: after the HONOR checks, TCL Android TV testing found that the focused YouTube WebView held D-pad focus. The final APK adds `PlayerRemoteToolbar`, `MainActivity.dispatchKeyEvent` interception, and an app-drawn selection ring over the shared toolbar: MENU/INFO enters the mode, D-pad Left/Right moves the ring, OK activates the icon, and BACK closes it. The final APK SHA-256 is `2e9d3b750683e0c7599ace13ccc445f5fc1a43e821b799016f95e3faf56830d1`. On TCL (`Smart TV Pro`/`G15`, Android 14), 2.89 installed over 2.71; the five-icon toolbar and remote Favorite/Mute/Select channel flows passed with 0 old back-arrow nodes, and the guide was restored to `7on` / All channels / 3 channels. `MainActivitySmokeTest` now hides the toolbar, sends MENU/INFO and the D-pad through the real Activity, toggles Mute/Unmute with OK, returns to Select channel with two Left presses, and exits with OK; full suite 47 tests (43 pure JVM), lint 0 errors, 19 warnings. The Magic 7 Pro device check above remains on the earlier `a187dd6b…` build because it was offline before the final APK could be reinstalled. The X7 was later reconnected over wireless ADB and retested on the final `2e9d3b75…` APK, including the remote selection ring, Favorite, Mute/Unmute and Select channel flows; its guide was restored to Favorites + TV, 25 channels, blank search.

40. In 2.90 the Android launcher icon was fixed. The manifest now uses `@mipmap/ic_launcher` and `@mipmap/ic_launcher_round`. Added adaptive-icon XML for API 26+, a vector background, a transparent 108 dp foreground bitmap with a larger TV/play mark, and legacy mipmaps for API 23–25; the splash icon is unchanged. `tools/generate_assets.py` now generates the launcher foreground and legacy mipmaps. Build number 40, versionName 2.90, versionCode 290. The host build passes 47 tests (43 pure JVM), lint 0 errors, 25 warnings. On HONOR X7 (Android 15), 2.90 installed over the final 2.89 build via wireless ADB with app data preserved and installed hash a9cc2e389e98b8862fb4afe6ef918871c0d47b3743e802dd42cdb8250bb65ca3; the Launcher3 app drawer showed PowerTV at the same tile size as neighboring icons with the TV/play mark filling the tile, and the guide remained Favorites + TV, 25 channels, blank search. On HONOR Magic 7 Pro (Android 17), 2.90 installed with the same hash but the device was on its lock screen, so the launcher icon was not visually rechecked. On Xiaomi Pad 5 (Android 13), 2.90 installed over the final 2.89 build with data preserved and the same installed hash; the second home page showed the PowerTV adaptive icon at normal tile size, and the app launched to its saved FUEL TV player with the five-icon toolbar and favorite intact. Mi Pad install is no longer pending.

41. In 2.91 the guide filters are ordered **TV, Radio, YouTube, Favorite** in both the compact `LazyRow` and the roomy `Row` of `HomeScreen`. `MainActivitySmokeTest` asserts the order from the semantics bounds and exercises the YouTube remote path; `MainActivityPhoneLandscapeTest` asserts the same order for the compact 892×412 dp layout. In the YouTube player, `remoteToolbarKeyHandler` now ignores keys while a capture preview is open, keeps MENU/INFO entry, and opens the toolbar with the ring on Select channel on a D-pad Down when no ring is active. Inside the ring, Down is consumed; D-pad Up clears the ring, hides the app toolbar, and returns the key to YouTube. The YouTube footer hint now reads `YouTube embed • D-pad Down: app controls • BACK: guide`. Build number 41, versionName 2.91, versionCode 291. The host build passes 47 tests (43 pure JVM), lint 0 errors, 25 warnings. On TCL Android TV (Android 14), 2.91 installed over 2.90 with data preserved and installed hash `341bd66c7febfaab0e4d0186c969e2e87df184cadc4e7318ba6b5478355a20cd`; one D-pad Down after auto-hide opened the toolbar with the ring on Select channel, Up hid the app toolbar and returned the key to YouTube, Right twice plus OK muted and unmuted, and Left twice plus OK on Select channel returned to the guide. The saved All the K-POP player opened the test, and the guide showed the new icon order with YouTube selected, blank search, All categories/letters/countries and 4,329 channels; no channel, favorite, search or filter edits were made and mute was restored. On HONOR X7 (Android 15), 2.91 installed over 2.90 with data preserved and the same hash; the compact guide showed TV, Radio, YouTube, Favorite left to right, the moved YouTube badge toggled 2 channels and restored All channels with 14 channels, and the saved `k-pop` search was preserved. A D-pad Down opened the ring on Select channel and OK returned to the guide; no favorites or channels were changed. On Xiaomi Pad 5 (Android 13), 2.91 installed over 2.90 with data preserved and the same hash; the roomy guide showed TV, Radio, YouTube, Favorite left to right while preserving the Thailand country filter, blank search, All channels, 191 channels and the FUEL TV favorite. The Mi Pad was left on the guide after the check.
