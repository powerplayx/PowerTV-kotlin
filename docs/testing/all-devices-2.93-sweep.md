# All-device 2.93 sweep — 2026-12-30

After v2.93 became the latest GitHub release, every ADB-visible device was
cold-started and rechecked. Three devices were reachable: TCL Android TV,
HONOR X7 and Xiaomi Pad 5. The HONOR Magic 7 Pro was not reachable.

| Device | Android | Installed version | Installed `base.apk` SHA-256 | Cold-start update prompt | Guide version | Preserved guide view |
|---|---|---|---|---|---|---|
| TCL Android TV (`Smart TV Pro` / G15) | 14 | 2.93 / versionCode 293 | `cfcbb0f4ad7d0c572eecb47bb823733a7016adf8cc88036818f8b7d7af44b48d` | None | `v2.93` | YouTube filter selected, blank search, All countries, 4,329 channels |
| HONOR X7 (`JMS-L09`) | 15 | 2.93 / versionCode 293 | `cfcbb0f4ad7d0c572eecb47bb823733a7016adf8cc88036818f8b7d7af44b48d` | None | `v2.93` | Search `k-pop`, All channels, 14 channels |
| Xiaomi Pad 5 (`21051182G`) | 13 | 2.93 / versionCode 293 | `cfcbb0f4ad7d0c572eecb47bb823733a7016adf8cc88036818f8b7d7af44b48d` | None | `v2.93` | Thailand country filter, blank search, All channels, 191 channels |

## Procedure and result

- `adb devices -l` enumerated only those three devices. No emulator binary or
  AVD was present in this environment.
- Each device was force-stopped and restarted into PowerTV with GitHub's latest
  release at v2.93. After ten seconds the current screen was captured: all
  three resumed their saved player and showed no **Update available** dialog,
  so the v2.93 release is not offered to itself.
- System BACK was then sent from each player. The guide on every device
  contained a `v2.93` text node, and the search/filter state in the table above
  was intact.
- The installed APKs on all three devices were the official release hash
  `cfcbb0f4ad7d0c572eecb47bb823733a7016adf8cc88036818f8b7d7af44b48d`.
  No channels, favorites, search text, filter selections or recordings were
  changed by this sweep.

## HONOR Magic 7 Pro

The previously paired Magic 7 Pro (`adb-AXUG025107000377-hiHbi5`) was not
available: its mDNS name did not resolve, `adb mdns services` listed no
services, and the last known ADB endpoints at `192.168.1.140` (ports `37183`
and `42915`) were refused. Its last recorded install remains 2.90; 2.91–2.93
could not be installed or visually checked. The device was not unlocked.

See the per-device reports for the detailed 2.93 results:

- [TCL Android TV](tcl-android-tv-device-test.md)
- [HONOR X7](honor-x7-device-test.md)
- [Xiaomi Pad 5](mi5-device-test.md)
- [HONOR Magic 7 Pro](honor-magic7-pro-device-test.md)
