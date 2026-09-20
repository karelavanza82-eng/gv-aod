# GV Clock Widgets

Separate Android application (`com.gv.clockwidgets`), installable alongside Afterglow on Android 10+.

## Bluetooth Auto Connect widget — v1.6

The launcher widget picker includes a fixed **1×1 Bluetooth Auto Connect** control with a black background, red Bluetooth icon, and white ON/OFF state. Tap anywhere on the widget to toggle Bluetooth. The tap runs through a transparent foreground control so Android can deliver touch haptics reliably; a confirmation pulse accompanies on and a short tick accompanies off.

- **OFF → ON** enables Bluetooth, then Android reconnects available paired devices according to their saved profile and device settings.
- **ON → OFF** disables Bluetooth directly from the widget.

The first tap on Android 12 or newer requests Nearby devices permission. Because Android prohibits direct Bluetooth toggles for apps targeting Android 13 or newer, this sideloaded utility intentionally uses the Android 12 compatibility target. If a phone still rejects a direct toggle, the widget falls back to the system Bluetooth control. The widget does not scan, collect location, choose between paired devices, or run a background service.

Open GV Clock Widgets and tap **Add Bluetooth control widget**, or add **Bluetooth Auto Connect** from the launcher's widget picker.

## Bike collection — v1.2

Six illustrated, vector-rendered bikes: V-twin Cruiser, Heritage Bullet, Café Racer, Sunday City Cycle, Trail Mountain Bike, and Longhaul Chopper. Each has different frame, seating, handlebar and mechanical details. The original nine faces remain available, for fifteen total faces. Existing saved face indices and colors are preserved.

**Rear / left wheel = hours. Front / right wheel = minutes.** Each wheel has exactly twelve spokes, beginning at the top and advancing clockwise. Wide active pointers, bright rim beacons and large hub numbers take visual priority over the subdued body and inactive spokes. Bike illustrations face right.

- Hour spoke: `hourOfDay % 12`. Midnight and noon use the top spoke.
- Minute spoke: integer `minute / 5`, representing 00, 05, …, 55.
- Five slots on the active minute spoke represent `+0 … +4`, hub to rim. The contrasting slot at `minute % 5` identifies the exact minute. A matching five-slot indicator and offset label appear between the wheels.
- At 10:37, the left pointer selects 10, the right pointer selects 35, and its third slot (+2) is selected. Hub numbers read 10 and 37.
- At 23:59 → 00:00, both pointers move to the top and the innermost minute slot activates. Hub numbers respect the 12/24-hour setting; hour spoke geometry always uses 12 hours.

Choose a bike from **Clock face / bike style** or tap its gallery card. Customize background, foreground, accent, date and 12/24-hour mode. Transparent mode clears the surrounding card while retaining solid wheel dial plates to keep frame tubes and wallpaper from obscuring time. Illustrations are original stylized drawings inspired by the supplied references, without manufacturer logos.

## Installation and use

Install the APK, open GV Clock Widgets, select a face, and tap **Add clock to home screen**. Alternatively, use the launcher's Widgets picker. Tap a placed clock to customize it and **Save widget**. Each widget retains independent settings. Resizing preserves face proportions. A wider widget makes the exact-minute slots easier to see.

**Enable precise clock updates** opens Android's Alarms & reminders permission. With permission, minute-boundary non-wakeup alarms update widgets while the device is active; without permission, updates can be delayed. Doze and OEM restrictions may defer updates until wake. No foreground service, accessibility service, network access or continually held wake lock is used.

## Build and verification

Use JDK 21 and the repository Gradle wrapper:

```sh
./gradlew :clock-widgets:assembleDebug :clock-widgets:lintDebug :clock-widgets:assembleDebugAndroidTest
```

Module APK: `build/outputs/apk/debug/clock-widgets-debug.apk`. Distributed APKs use the existing local Android debug signing key; v1.6 has versionCode 7.

The instrumentation suite verifies all fifteen faces advancing, six bikes across all sixty exact-minute slots on the right wheel, all twenty-four hour readings on the left wheel, midnight/noon mapping, transparent corners, independent persistence, real AppWidgetHost binding/updates/resize, and Bluetooth-widget binding without changing Bluetooth state. Run with `:clock-widgets:connectedDebugAndroidTest` on an emulator or test device.

The renderer contact sheet is generated in the test app's private `files/clock-gallery.png`; it is a verification artifact. Physical Nothing Launcher and long-duration OEM idle behavior remain unverified.

v1.6 fixes haptic delivery by handling widget taps through a transparent foreground activity and retaining an explicit vibration fallback. It also changes the widget to black, red, and white. Automatic reconnection to physical paired hardware and felt vibration strength remain physical-device verification boundaries.
