# gv-aod

**Afterglow** is an experimental Android lock-screen display studio. Build a freeform composition or choose a live template, then show it during a lock cycle without replacing or bypassing Android's native keyguard.

> [!IMPORTANT]
> This is a full-screen accessibility overlay on a temporarily awakened display—not a device manufacturer's low-power native AOD. Battery use and wake behavior vary by phone. Read [Limitations](#limitations) before installing.

## Templates

| gScreen | Stacked · Mint teal | Stacked · OLED |
| --- | --- | --- |
| ![gScreen charging template and color controls](preview-gscreen-color-controls.png) | ![Stacked clock in the Mint teal theme](preview-stacked-clock.png) | ![Stacked clock in the OLED theme](preview-stacked-oled.png) |

### Custom

A freeform layer editor for:

- Text, stickers, date, battery, and eleven clock faces, including color-customizable Tube and Petal reference styles
- Transparent PNG, JPEG, and WebP images
- Drag positioning, z-order, rotation, flipping, font, alignment, solid colors, and gradients
- Image scaling from 1–500% with the slider or exact sizing up to 10,000%
- Optional on-device ML Kit subject segmentation with original-image restoration

### gScreen

A minimalist charging layout inspired by `charging_screensaver_spec.md`:

- OLED-black canvas with a bottom-up battery rail
- Live battery percentage, charging status, clock, and 80%/100% milestones
- Android time-to-full data when the device provides it; unavailable estimates stay blank
- Custom foreground color with white as the default
- Short count-up animation that settles into a static display

### Stacked

A chunky two-row clock based on `stacked_clock_screensaver_spec-v2.md`:

- Custom background and clock/accent colors
- Mint teal, OLED stealth, Solar amber, Lavender, Matcha, and Cyber neon presets
- Adjustable clock scale and row spacing
- 12/24-hour time, date, weather-style row, and charging-footer controls
- Manual temperature value with Celsius/Fahrenheit conversion

The weather-style value is deliberately manual. Android does not expose a general built-in weather feed, and the app does not present sample weather as live data.

### Depth

A layered photo lock screen based on [`depth_lockscreen_spec.md`](depth_lockscreen_spec.md):

- The original photo becomes a full-screen, softened, dimmed, and vignetted backdrop
- A huge live clock places minute digits at the back and hour digits at the front
- An on-device ML Kit subject cutout is composited between the minute and hour digits
- Adjustable subject scale and horizontal/vertical position
- Adjustable clock color, font, scale, and vertical position
- Optional date and decorative flashlight/camera corner details

The corner icons are visual design elements. Tapping the display still reveals Android's secure keyguard; the app does not imitate functional lock-screen shortcuts.

## Requirements

- Android 10 or newer
- A configured Android lock screen (PIN, password, pattern, or swipe)
- Accessibility-service access for the optional lock-cycle display
- JDK 17 or 21 and Android SDK Platform 36 to build from source

## Build and install

Clone the repository and build the debug APK:

```bash
git clone https://github.com/gvgbalaji/gv-aod.git
cd gv-aod
export ANDROID_HOME="$HOME/Android/Sdk"
./gradlew assembleDebug
```

Install it with ADB:

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

The project compiles against API 36, targets Android 15, and has a minimum SDK of Android 10.

## Enable the lock-cycle display

1. Open **Afterglow**.
2. Choose **Custom**, **gScreen**, **Stacked**, or **Depth** in the Design tab.
3. Open **Lock screen** and tap **Set up lock-screen access**.
4. Enable **Afterglow lock-screen display** in Android Accessibility.
5. Turn on **Show after locking**.
6. Lock the phone with its power button.

Tap the Afterglow display to reveal Android's native lock screen, then authenticate normally. Turning **Show after locking** off or disabling the accessibility service stops the behavior.

For sideloaded apps, Android may first require **App info → menu → Allow restricted settings**.

## Privacy and security

Afterglow's accessibility service is narrowly configured for the lock-cycle display. It:

- Does not read screen content
- Does not capture typed text or credentials
- Does not enter a PIN or bypass authentication
- Does not replace Android's secure keyguard
- Removes its window after tap dismissal or successful unlock

Imported images are copied into app-private storage. No gallery permission is retained. ML Kit background removal runs on-device, although Google Play services may download its segmentation model on first use.

## Display and power controls

- Ambient-brightness cap
- 15, 30, 60, or 300-second timeout, or display until tapped
- Minute-based pixel shifting
- Proximity-sensor pocket protection
- Wake-loop suppression after timeout-generated screen-off events

Short timeouts and static, dark designs are the safest starting point.

## Verification

The current version is **2.4** (`versionCode 6`). On the API 36.1 emulator:

- Clean build and Android lint passed with zero errors
- AndroidJUnitRunner passed 10 renderer, persistence, transform, and image tests, including the exact Depth layer order
- The standalone lock-cycle policy passed 12 assertions
- All four template choices and the Depth customization panel were exercised through the UI
- A reference photo was imported through Android's document picker; a rejected segmentation stayed recoverable and retained the original photo

Run the main checks locally:

```bash
./gradlew clean assembleDebug lintDebug assembleDebugAndroidTest

adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w \
  com.gv.afterglow.test/androidx.test.runner.AndroidJUnitRunner
```

See [VERIFICATION.md](VERIFICATION.md) for detailed evidence and remaining device checks.

## Limitations

- Afterglow cannot integrate with proprietary OEM AOD or Glyph APIs through this ordinary Android app.
- The overlay consumes more power than hardware-backed ambient-display modes.
- OEM background restrictions, keyguard timing, proximity behavior, charging estimates, fast-charge detection, OLED luminance, and battery impact need validation on each physical device.
- `computeChargeTimeRemaining()` and instantaneous charging current are not available on every Android device. Missing data is not fabricated.
- The accessibility wake pulse uses a deprecated Android screen wake-lock API and may be restricted by future platform releases.

## Project structure

```text
app/src/main/java/com/gv/afterglow/
├── MainActivity.java          # template picker and editor controls
├── AodCanvas.java             # shared preview/lock-screen renderer
├── GScreenRenderer.java       # charging-rail template
├── StackedClockRenderer.java  # stacked-clock template
├── DepthLockRenderer.java     # layered photo, clock, and cutout template
├── ImageAssets.java           # private image import and subject segmentation
├── LockScreenService.java     # lock-cycle accessibility overlay
├── LockSession.java           # testable lock-cycle policy
└── DesignLayer.java           # persisted freeform layer model
```

The application is written in Java and intentionally keeps its UI and renderer native and dependency-light.

## Afterglow 2.5 — bike clocks and Depth composition

In **Custom → + Clock**, choose Bike · Cruiser, Bullet, Café racer, City cycle, Mountain bike, or Chopper. These six faces share their vector renderer with GV Clock Widgets: left/rear wheel shows hours, right/front wheel shows minutes, and five contrasting slots identify the exact minute. New bike layers use a matching accent preset; the layer color changes the time highlights. Resize, drag, rotate and flip them using the existing layer controls. They render through the same Custom canvas in the editor and lock display and respect display brightness.

In **Depth → CLOCK**, use **Clock height (fixed width)** (50–200%) to stretch or compress digits vertically without changing their width. **Hours vertical offset** and **Minutes vertical offset** move the two groups independently (−30% to +30% of canvas height). **Hour / minute spacing** moves the groups closer together or farther apart horizontally (−30% to +30% of canvas width, split equally between the two groups). Existing Clock scale and Clock vertical position still move/scale the pair together. Extreme combinations can intentionally overlap or extend beyond the canvas.

New composition settings auto-save and default to the previous rendering. **Reset clock composition** restores clock scale, overall position, height, individual offsets and spacing; photo and other Depth settings remain as configured. Minutes continue behind the cutout and hours in front.

Installable build: `afterglow-v2.5.apk` (versionCode 7). Shared renderer source: `shared/src/main/java/com/gv/clock/BikeFaceRenderer.java`, compiled by both app modules.

## Afterglow 2.6 — Horizon clocks, battery designs and information sizing

**Custom → + Clock → Horizon** offers Sunrise, Sunset, Stars, Dusk and Dawn. Heavy two-row numerals mask a continuous landscape photo. The minute row fills bottom-to-top by `0.01 + 0.99 * minute / 59`: exactly 1% at :00 and 100% at :59, resetting on the next hour. The hour row uses the equivalent 24-hour progression `0.01 + 0.99 * hour / 23`. The unfilled digit silhouette stays visible. Fill percentages describe vertical height, not ink area or astronomical sunrise/sunset times. Use the layer size and position controls to compose it with other elements; the selected layer color controls its frame and caption. Photo textures remain in their original colors. Textures and the built-in image generation prompt are documented in `docs/horizon-assets.md`.

**Custom → + Info → Battery** offers Percentage, Halo ring, Segmented gauge, Liquid capsule and Orbital charge. They use the live battery level, show exact percentages, and have adjustable Battery size and layer color. Select an existing battery layer to switch its style. Custom date layers have Date size; bike/Petal clock layers expose a separate Date scale. Existing standalone date and battery settings remain compatible.

Fixed templates now expose gScreen Battery percentage scale, Stacked Date scale and Battery footer scale, and Depth Date scale. The Lock screen settings also expose Home-screen widget date scale. Template/widget scaling ranges from 50–150%; embedded Custom clock dates support 50–200%. Settings auto-save. Large combinations can overlap adjacent content; use smaller values where space is tight.

Install `afterglow-v2.6.apk` (versionCode 8). The built-in sky textures work offline.
