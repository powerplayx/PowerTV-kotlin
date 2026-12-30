# PowerTV 2.97 — radio visualizer D-pad controls

**Date:** 2026-12-30  
**Build:** PowerTV Kotlin 2.97 (build 47, versionCode 297)  
**Device:** TCL Smart TV Pro (`G15_4K_GB`, Android 14 / API 34), wireless ADB

## Change

- While an audio-only/radio player has surface focus:
  - D-pad **Up** selects the previous visualizer mode.
  - D-pad **Down** selects the next visualizer mode.
  - D-pad **Left/Right** reveals and focuses the bottom controls.
  - The stage keeps tap-to-cycle and shows the updated “Tap / ↑↓ to switch” hint.
- The hint line in the player controls overlay now reads
  `D-pad ↑/↓: Wave / EQ / Off • ◀/▶: controls • BACK: guide` for radio.

## Verification

- Host suite: **59 tests** passed, including the new forward/backward visualizer
  mode cycle test.
- TCL Android TV: installed the 2.97 debug build over 2.96 with data preserved
  and granted `RECORD_AUDIO`. Opened `Cool Farenheit` (radio) in the player with
  real Wave/EQ capture active.
- With the video/radio surface focused, pressed D-pad Down twice and Up:
  `visualizer_mode` changed `WAVE → EQ → NONE → EQ`, and Up from EQ returned to
  `WAVE`. The persisted `power_tv_player.xml` pref was checked after each key.
- Pressed D-pad Right: focus moved to the bottom toolbar (Select channel button
  focused); BACK returned focus to the radio surface and Up/Down worked again.
