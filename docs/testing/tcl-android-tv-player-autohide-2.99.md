# PowerTV 2.99 — direct-player toolbar auto-hide

**Date:** 2026-12-30  
**Build:** PowerTV Kotlin 2.99 (build 49, versionCode 299)  
**Device:** TCL Smart TV Pro (`G15_4K_GB`, Android 14 / API 34), wireless ADB

## Change

Direct playback (TV, radio and other ExoPlayer channels) now runs the normal
5.5-second toolbar auto-hide timer even while a toolbar button has focus. The
default **Select channel** focus on TV channels had been suspending that timer
indefinitely.

When the timer fires, the toolbar and footer are removed and focus returns to
the full-screen video surface or radio stage. Revealing the toolbar with D-pad
Down/Up starts a fresh timer, and moving between toolbar buttons restarts it.
The timer still waits while playback is paused or buffering.

## Verification

- Host suite: **64 tests** passed, including the direct toolbar auto-hide
  playing-only delay policy.
- The 2.99 debug build was installed over 2.98 and reported
  `versionName 2.99`, `versionCode 299`.

`AMC Thrillers` (direct HLS video) was opened with the toolbar visible. At that
point the UI hierarchy showed the focused node at `[599,811][745,957]`,
matching **Select channel**, with one Select channel accessibility node:

![TV player with Select channel focused and the toolbar visible](tcl-android-tv/player-select-focus-auto-hide-2.99.png)

After leaving the player idle for 7 seconds:

- the UI hierarchy contained **0** Select channel nodes;
- focus had moved back to the full-screen surface at `[0,0][1920,1080]`.

Because the direct-player timer only runs while `isPlaying` is true, this also
confirms the channel was actively playing when the toolbar disappeared.

The reveal and navigation path was then checked:

1. D-pad **Down** from the hidden state revealed the toolbar
   (`0 → 1` Select channel nodes) without stealing focus from the surface.
2. A second **Down** focused **Select channel** at `[599,811][745,957]`.
3. **Right** moved focus to **Favorite** at `[768,824][888,944]`:

![Toolbar navigation focused on Favorite](tcl-android-tv/player-favorite-focus-auto-hide-2.99.png)

4. After another 7 seconds idle, the toolbar was hidden again:
   **0** Select channel nodes and full-screen focus at `[0,0][1920,1080]`.
5. D-pad **Up** revealed the toolbar once more (`0 → 1` nodes).

The TV's previously saved guide/player state was backed up before temporarily
selecting `AMC Thrillers` for this check and restored before installing the
final release APK. The final 2.99 release was installed over the debug build
with that state preserved and reported `versionName 2.99`, `versionCode 299`.
