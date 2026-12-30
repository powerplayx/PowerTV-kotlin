# PowerTV 2.98 — player defaults and YouTube D-pad handoff

**Date:** 2026-12-30  
**Build:** PowerTV Kotlin 2.98 (build 48, versionCode 298)  
**Device:** TCL Smart TV Pro (`G15_4K_GB`, Android 14 / API 34), wireless ADB

## Changes

- **TV/video channels:** opening a direct video channel focuses the
  bottom-toolbar **Select channel** button by default. Radio keeps focus on its
  stage so D-pad Up/Down can change the visualizer.
- **Radio:** a player with no saved visualizer choice starts at **None**. None
  shows the normal `AUDIO ONLY · LIVE RADIO` status and
  `Visualization off · Tap / ↑↓ to switch`, without `AUDIO ACCESS NEEDED` or an
  audio-permission request. Selecting Wave/EQ while access is missing opens the
  system prompt; allowing access applies the selected mode.
- **YouTube:** while the PowerTV toolbar is closed, D-pad keys go straight to
  the embedded YouTube player and no longer wake the PowerTV overlay.
  D-pad **Down** opens the PowerTV toolbar with Select channel focused;
  D-pad **Up** closes it and returns native focus plus the Up key to YouTube's
  own controls.
- Host suite: **63 tests** passed, including new default-focus, default-None and
  visualizer-mode policy tests and an expanded YouTube remote smoke test.

## Verification

The 2.98 debug build was installed over 2.97 with app data preserved
(`versionName 2.98`, `versionCode 298`).

The final 2.98 release APK was then installed over the debug build with the
same certificate and data preserved. The package again reported
`versionName 2.98` and `versionCode 298`; `AMC Thrillers` opened with the same
`Select channel` focus node at `[599,811][745,957]`.

### TV channel default focus

`AMC Thrillers` (direct video) opened in the player. The UI hierarchy reported
the full-screen surface was no longer focused. The focused node was
`[599,811][745,957]`, matching the **Select channel** button (`[640,852][705,917]`)
which showed the white focus ring and enlarged highlight.

![AMC Thrillers player with Select channel focused](tcl-android-tv/player-select-focus-2.98.png)

### Radio default and permission behavior

For the radio check, `RECORD_AUDIO` was revoked, `visualizer_mode` was removed
from `power_tv_player.xml`, and `Cool Farenheit` was set as the last channel.
After launch:

- the stage showed `AUDIO ONLY · LIVE RADIO` and
  `Visualization off · Tap / ↑↓ to switch`;
- no `AUDIO ACCESS NEEDED` state appeared;
- no Android permission dialog appeared.

![Radio player defaulting to None without audio access](tcl-android-tv/radio-none-default-2.98.png)

Pressing D-pad **Down** then opened the system prompt
**Allow PowerTV to record audio?** with **While using the app**, **Only this
time** and **Don’t allow**:

![Radio D-pad Down requests audio access only when Wave is selected](tcl-android-tv/radio-audio-permission-2.98.png)

While the prompt was visible, `power_tv_player.xml` still had no
`visualizer_mode`. After tapping **While using the app**, the pending selection
was applied: `visualizer_mode` became `WAVE` and the real Wave drawing started.
The test preferences and permission were restored afterward.

### YouTube Up/Down handoff

`All the K-POP` (embedded YouTube) was opened and allowed to reach stable
playback. With the PowerTV toolbar visible:

1. D-pad **Up** removed the toolbar (Select channel nodes `1 → 0`); it stayed
   hidden after 1.2 seconds.
2. A second **Up** while YouTube owned focus kept the toolbar hidden
   (`0` nodes).
3. D-pad **Down** reopened the PowerTV toolbar (`0 → 1`); it remained visible.
4. Up closed it again, a further Up kept it hidden, and Down reopened it.

The native YouTube control bar was then opened. D-pad **Down** displayed the
PowerTV toolbar over the YouTube controls:

![PowerTV toolbar shown by D-pad Down over native YouTube controls](tcl-android-tv/youtube-dpad-down-toolbar-2.98.png)

D-pad **Up** hid the PowerTV toolbar and left YouTube's controls in place. The
UI hierarchy reported native YouTube focus on the **More videos** button at
`[1230,960][1576,1056]`, with zero **Select channel** nodes:

![D-pad Up returns focus to the native YouTube controls](tcl-android-tv/youtube-dpad-up-controls-2.98.png)

In a second run, after returning from the PowerTV toolbar while the native
controls were hidden, focus landed on YouTube's **Show player controls**
button; pressing OK revealed YouTube's native control bar and changed that
button to **Hide player controls**. This confirms the Up handoff returns to
YouTube's control layer rather than merely hiding the PowerTV overlay.
