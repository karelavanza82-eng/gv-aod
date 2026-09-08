# Specifications for Custom Android Always-On Display (AOD) Personalisation App

This document serves as a complete, production-ready implementation guide for **Codex** to build a comprehensive, feature-rich Android Always-On Display (AOD) Customisation and Personalisation application.

The design integrates features from state-of-the-art AOD tools, implementing dual system-integration pathways (**Shizuku/ADB** and **AccessibilityService Overlay**) to provide deep system control and safe visual personalization without requiring root access.

---

## 1. System Architecture & Core Integration Paths

To provide advanced customization without rooting the device, the app must implement two distinct system-level communication frameworks:

### Architecture A: Shizuku / ADB WRITE_SECURE_SETTINGS (Native Control)
*   **Mechanism**: Connects to the running Shizuku service on the device to obtain wireless ADB-level permissions.
*   **Target API**: Accesses and modifies Android's system settings database under `Settings.Secure` and `Settings.System`.
*   **Primary Functions**:
    *   **Native AOD Toggle**: Standardized enabling/disabling of the system AOD.
    *   **Minimum Brightness Controller**: Overrides default limits to scale AOD brightness dynamically between `0%` and `100%`.
    *   **Display Timeout**: Configures secure system values to auto-dismiss AOD after `N` seconds.
    *   **Gesture Configuration**: Enables system gestures like tap-to-wake or raise-to-wake directly via secure settings modifications.
    *   **Battery Restriction Override**: Force-enables AOD even when system low-power battery saver limits are active.

### Architecture B: Accessibility Service Overlay (Visual Customization)
*   **Mechanism**: Implements an `AccessibilityService` that binds to `android.permission.BIND_ACCESSIBILITY_SERVICE`.
*   **Primary Functions**:
    *   **Screen State Detection**: Receives system broadcasts when the screen turns on or off to trigger overlay display.
    *   **Overlay Drawing**: Dynamically draws canvas overlays on top of the native system AOD without destroying or hiding the system clock, battery indicators, or notifications.
    *   **System Event Handlers**: Performs system-level actions such as locking the screen or launching utility shortcuts when triggered by AOD gestures.

---

## 2. Core Feature Modules

### Module 1: Native AOD Tuning & System Integration (Shizuku-Driven)
*   **AOD Brightness Scale**: Override system limits to allow manual slider adjustments (0-100% value mapped to system minimum brightness values).
*   **Native Control Panel**:
    *   Enable/Disable system Always-On Display.
    *   Night Mode Toggle: Set warm color temperatures on AOD during pre-scheduled evening hours.
    *   Smart Gestures: Integrate tap-to-wake and lift-to-wake settings.
    *   Ignored Battery Restraints: Allow AOD to run during low-battery cycles by bypassing system-level power-saving throttling.

### Module 2: Ambient Edge Lighting & Music Visualization
*   **Music Visualizer Engine**:
    *   Detects active audio streams from local players or streaming providers (e.g., Spotify, Apple Music, YouTube Music).
    *   Renders animated edge lighting patterns around the screen borders in real time, reacting dynamically to frequency data.
*   **Edge-to-Edge Adaptive Curvature**:
    *   Detects device screen parameters, rounded corners, notch designs, and curved side edges.
    *   Scales visualization boundaries dynamically to conform seamlessly with the physical display edges.
*   **Dynamic Artwork Palette Extraction (Color Sync)**:
    *   Extracts prominent color hexes from currently playing track album artwork.
    *   Applies artwork colors to visualizer animations in real time with seamless fading transitions as tracks change.
*   **Fullscreen Interruption Handlers**:
    *   Hides all active visualizer overlays immediately when any fullscreen app (e.g., games, video players) is launched.

### Module 3: System-Overlay Widgets & Media Controls
*   **Interactive Clock faces**: Includes a library of aesthetic presets:
    *   Google Pixel Analog / Digital styles.
    *   Nothing Phone (1) & (2) dotted matrix styles.
    *   Retro 8-bit, Flip Clock, and Nike-inspired watch faces.
    *   Solar System and Dual-Timezone clocks.
*   **AOD Media Controller**:
    *   Displays active track title, artist name, and album cover.
    *   Includes a fully interactive seek-bar, track forward/back toggles, and play/pause buttons directly on the AOD layer.
*   **Interactive Notifications Tracker**:
    *   Renders active app notification icons.
    *   Enables users to swipe notifications to dismiss or tap to view quick previews directly from the locked screen.
*   **Standby Desk Mode**:
    *   Enables automatic horizontal/landscape rotation when the device is docked or charging.
    *   Transforms the device into a Smart Nightstand Display with extra large digital/analog clocks, dimmed night themes, and charging rate/time estimations.

### Module 4: DIY Theme Creator & Layout Canvas
*   **Visual Layout Canvas**: A drag-and-drop customization interface allowing users to arrange and layer elements:
    *   Custom image layers (supporting transparent PNG overlays).
    *   Custom text widgets (with fonts, sizing, colors, and alignments).
    *   Stickers, emojis, and system metric overlays.
*   **Layer Ordering**: Manage layers (bring to front, send to back, coordinate alignment) for clock, text, and graphics.
*   **AI Portrait Cutout / Sticker Generator**:
    *   Integrates local/on-device machine learning (such as ML Kit Segmentation API) to isolate subjects from user-uploaded gallery images with a single tap.
    *   Converts cutouts into transparency-masked stickers ready to overlay onto the AOD layout.

### Module 5: OLED Screen Safeguards & Battery Optimizers
*   **Pixel-Shifting Burn-In Prevention**:
    *   Periodically shifts all static visual elements (such as clocks, custom images, and text) on the display by a few pixels in random coordinate vectors.
    *   Prevents OLED/AMOLED permanent image retention.
*   **Smart Pocket Mode**:
    *   Monitors the device proximity sensor when the screen is turned off.
    *   Instantly disables the overlay and dims AOD entirely if the proximity sensor detects the device is inside a pocket, face down, or in a dark, enclosed environment.
*   **Animation Sleep Timer (Power Saver)**:
    *   Stops high-draw rendering loops or spinning clock animations after a custom timeout (e.g., 15-30 seconds), switching to a static display to protect battery health.
*   **Screen Dimming Adjustments**: Automatically decreases display brightness to lowest thresholds in zero-lux environments.

---

## 3. Native Android Permissions Blueprint

To implement all modules successfully, the Android Manifest must declare and handle the following permissions:

### Standard Permissions
```xml
<!-- Required to keep CPU active during visualizer rendering and AOD display -->
<uses-permission android:name="android.permission.WAKE_LOCK" />

<!-- Re-initiates settings monitor and background states on device reboot -->
<uses-permission android:name="android.permission.RECEIVE_BOOT_COMPLETED" />

<!-- Necessary for Accessibility Service drawing and background music monitoring -->
<uses-permission android:name="android.permission.FOREGROUND_SERVICE" />

<!-- Core internet permission for telemetry/analytics (if enabled) -->
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

### Sensitive Permissions
```xml
<!-- Required for overlay drawing and screen state monitoring via AccessibilityService API -->
<uses-permission android:name="android.permission.BIND_ACCESSIBILITY_SERVICE" />

<!-- For DIY Canvas image loading (Android 13+) -->
<uses-permission android:name="android.permission.READ_MEDIA_VISUAL_USER_SELECTED" />
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />

<!-- To permit write access to secondary storage when saving exported/shared DIY Themes -->
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />

<!-- Allows AOD overlay to display notifications on the lockscreen -->
<uses-permission android:name="android.permission.POST_NOTIFICATIONS" />
```

---

## 4. Implementation Guidelines for Codex

### Phase 1: Initialize Project Structure & Permissions (Core Setup)
1. Set up a Kotlin-based Android project with `minSdkVersion` 29 (Android 10) and `targetSdkVersion` 35 (Android 15 compatibility).
2. Register the `AccessibilityService` in `AndroidManifest.xml` with an accessibility config XML setting `canRetrieveWindowContent="false"` and `accessibilityFlags="flagDefault"`. Configure it to draw a `WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY` window over native UI.
3. Integrate the Shizuku Client library. Create a repository class `AodRepository` to verify Shizuku binding state and run commands using:
   `settings put secure <setting_key> <value>` via wireless shell execution.

### Phase 2: Secure Settings Override (Shizuku Actions)
1. Write functions to adjust screen brightness parameters:
   *   `aod_brightness_level`
   *   `always_on_display_mode`
2. Implement custom timeout profiles (`aod_timeout_seconds`) and gesture toggles (`double_tap_to_wake_up`, `lift_to_wake`).
3. Handle exceptions when Shizuku is not running or authorized, displaying a clean user prompt explaining wireless ADB setup steps.

### Phase 3: Accessibility Overlay & Screen Listener
1. In the `AccessibilityService`, register listeners for screen off (`ACTION_SCREEN_OFF`) and screen on (`ACTION_SCREEN_ON`) events.
2. When the screen goes off, inflate the custom AOD overlay layout using a `WindowManager`. Set layout flags:
   `FLAG_LAYOUT_IN_SCREEN | FLAG_LAYOUT_NO_LIMITS | FLAG_NOT_FOCUSABLE | FLAG_KEEP_SCREEN_ON`.
3. Build the core layout with support for notch cutouts by adding `layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES`.

### Phase 4: Audio Capture, Visualization & Edge Curves
1. Use Android's `Visualizer` class or capture system audio callbacks to stream frequency/waveform metrics.
2. In the visualizer view, draw animated paths (e.g., neon glowing strokes or pulsing particles) using the hardware-accelerated canvas.
3. Fetch device screen dimensions, rounded corner radii (`RoundedCorner` class), and notch information, dynamically mapping coordinates to render visualizer path vectors exactly inside display bounds.

### Phase 5: DIY Canvas & ML Portrait Cutter
1. Construct a simple, intuitive custom canvas view allowing drag-resize-reposition actions for multiple sub-views (clock, text block, custom PNG).
2. Integrate Google ML Kit Selfie Segmentation API. Implement an image picker that feeds selected bitmaps to the ML segmenter and outputs a transparency-masked cutout bitmap.
3. Create a layout serializer/deserializer using JSON format or system XML to save the customized layer layouts to local storage.

### Phase 6: AMOLED Safeguards
1. Set up a repetitive background task (using Kotlin coroutines or a Handler) that fires every 60 seconds when the screen overlay is visible.
2. On every tick, apply small, incremental translations (`translationX` and `translationY` offsets of 1-3 pixels) to all static layout elements to prevent screen burn-in.
3. Register sensor listeners for `Sensor.TYPE_PROXIMITY`. If a proximity event detects object occlusion, set the overlay window visibility to `View.GONE` and minimize screen power consumption immediately.
