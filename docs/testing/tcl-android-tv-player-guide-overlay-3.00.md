# PowerTV 3.00 — playback-preserving channel guide overlay

**Date:** 2026-12-31  
**Build:** PowerTV Kotlin 3.00 (build 50, versionCode 300)  
**Device:** TCL Smart TV Pro (`G15_4K_GB`, Android 14 / API 34), wireless ADB

## Changes

- **Select channel** now opens the channel guide as an overlay while the
  current player stays composed and keeps playing. The guide root uses a
  translucent dark scrim (`0.78` alpha), so the live video or radio stage is
  visible around the opaque channel cards.
- Opening the guide focuses and scrolls to the currently playing channel.
- Choosing a channel from the overlay replaces playback. BACK closes the
  overlay and returns to the same player; BACK from the player itself still
  closes playback and returns to the normal guide.
- The player stays alive while the guide or channel editor owns input. Player
  controls, key handling, focus requests and the YouTube remote-toolbar
  handler are disabled while the guide/editor is active.
- Host suite: **66 tests** passed. The smoke test now asserts that the YouTube
  WebView/player survives behind the guide, Back dismisses the overlay, and a
  second Back closes playback. `MainViewModelGuideOverlayTest` covers guide
  open/close and channel-change state transitions.

## Verification

The 3.00 debug build was installed over 2.99 and reported
`versionName 3.00`, `versionCode 300`.

### YouTube player behind the translucent guide

`All the K-POP` was playing. The PowerTV toolbar's **Select channel** action
was activated, and the guide overlay opened with the K-POP video visible
behind the translucent background. The `All the K-POP` guide card was focused:

![Translucent guide over playing YouTube video](tcl-android-tv/player-guide-overlay-youtube-3.00.png)

Two screenshots taken three seconds apart with the guide left open showed the
background video changing. In strips of guide background that are not covered
by opaque cards, the mean absolute pixel differences were:

| Region | Mean difference (R, G, B) |
|---|---|
| Header background | 23.2, 12.7, 9.1 |
| Filter-area background | 13.1, 9.1, 9.5 |
| Gap above the pager | 17.2, 20.0, 12.7 |

This confirms that the video beneath the overlay was advancing, not a frozen
frame.

BACK closed the guide overlay and returned directly to the YouTube player; the
UI hierarchy contained only the player's `Show player controls` control, and
the K-POP video was still showing.

### Channel change from the guide overlay

The guide was opened again, D-pad **Right** moved focus from **All the K-POP**
to **Allen Birdcam, Pretoria**, and **OK** selected it:

![Guide overlay with Allen Birdcam focused and the playing video still behind](tcl-android-tv/player-guide-overlay-select-another-3.00.png)

The overlay closed and the player switched to **Allen Birdcam, Pretoria**
(the player header and toolbar showed the new channel).

### Direct TV channel

`AMC Thrillers` opened in the direct ExoPlayer player. Pressing OK on the
player opened the same translucent guide overlay, with **AMC Thrillers**
focused on page 32 of 447:

![Guide overlay opened while a direct TV channel is playing](tcl-android-tv/player-guide-overlay-tv-3.00.png)

Bypassing the overlay with BACK returned to the `AMC Thrillers` player. After
reopening the overlay, D-pad **Left** focused **AMC Series Latin America** and
OK switched the direct player to that channel; once the new player revealed
its controls it showed the new channel name:

![Direct player switched to AMC Series Latin America from the guide overlay](tcl-android-tv/player-guide-overlay-tv-switched-3.00.png)

Android's `screencap` does not include the direct `SurfaceView` video pixels
(the capture shows black behind the guide), so the background-continuity
measurement was done on the YouTube playback above. The direct TV checks
verified the overlay entry, Back cancellation, focus restoration, and channel
switch through the real remote-key path.

The TV's original saved guide/player state was restored before installing the
final release APK. The final 3.00 release was installed over the debug build
with that state preserved and reported `versionName 3.00`, `versionCode 300`.
It launched into the restored `7HD 35` player with the Select channel toolbar.
