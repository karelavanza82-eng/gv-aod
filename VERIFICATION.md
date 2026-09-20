# Verification — Afterglow / 06

Validated on 2026-09-09 (version 2.4, version code 6):

- `assembleDebug lintDebug assembleDebugAndroidTest` passed with the Gradle 8.12.1 wrapper and JDK 25, with zero lint errors.
- AndroidJUnitRunner reported **OK (10 tests)**. The Depth tests verify the backdrop and additionally prove the requested minute → cutout → hour pixel order. Clock-face coverage now checks eleven distinct faces and their selected foreground color.
- Installed both APKs on the API 36.1 emulator. UIAutomator confirmed four selectable templates and the Depth photo, clock-color, font, scale, position, outline, date, and decorative-shortcut controls.
- Rechecked gScreen with the `%` glyph ending before the charge rail and the clock at 200% of its previous size; unavailable 80%/100% estimates render blank, and the former `Tap to open lock screen` canvas caption is no longer drawn.
- Imported the supplied reference photo through Android's document picker and confirmed it remained private app data and became the backdrop without obscuring the live clock. ML Kit rejected segmentation for that image on this emulator; the failure now leaves Afterglow running, displays a recoverable **Image not changed** dialog, and preserves the original instead of crashing during ML Kit graph cleanup.
- This emulator check validates native rendering, import, state, and segmentation failure handling. A successful subject cutout, visual edge quality, real lock-cycle display, OEM keyguard interaction, OLED luminance, and power use still require a compatible physical Google Play services device.

Validated on 2026-09-08 (version 2.3, version code 5):

- `assembleDebug lintDebug assembleDebugAndroidTest` passed with JDK 21 and zero lint errors.
- AndroidJUnitRunner reported **OK (8 tests)**. Added coverage for image sizes above the old 60% limit, the stacked-clock background/accent renderer, metadata/footer content, and retained gScreen rendering coverage.
- Installed both APKs on the API 36.1 emulator. UIAutomator confirmed three selectable templates, gScreen foreground color selection/reset with white as the default, and the Stacked customization panel. Imported an image through the document picker, entered 750%, and confirmed `size: 7.5` persisted. Visually inspected the Mint teal and OLED stacked themes in `preview-stacked-clock.png` and `preview-stacked-oled.png`, plus the gScreen controls in `preview-gscreen-color-controls.png`.
- The emulator validates app rendering and persistence, not physical-device weather, fast-charge detection, OEM keyguard behavior, OLED luminance, or power use. Stacked weather remains a clearly labeled manual value.

Validated on 2026-09-08 (version 2.2, version code 4):

- `assembleDebug lintDebug assembleDebugAndroidTest` passed with JDK 21. Lint reports zero errors.
- AndroidJUnitRunner reported **OK (7 tests)**. The new test renders a configured 53% gScreen frame, checks that both the active and inactive rail are visible, and covers milestone-time calculation/formatting.
- Installed both APKs on the API 36.1 emulator. The Design screen exposed the **Custom** and **gScreen** template controls; selecting gScreen persisted across reinstall/relaunch, hid Custom-only editing tools, and rendered live emulator battery state at 53%. See `preview-gscreen.png`.
- Emulator inspection covers the editor preview and shared renderer. Actual gScreen lock-cycle behavior, charge-time availability, fast-charge detection, luminance, and OLED power use still require a physical charging device; Android/OEM battery APIs may omit timing or instantaneous-current data.

Validated on 2026-09-07 (version 2.1, version code 3):

- `assembleDebug lintDebug assembleDebugAndroidTest` passed with JDK 21. Lint reports zero errors and 21 warnings; this is not physical-device or battery certification.
- Final APK and test APK installed successfully on the API 36.1 emulator. AndroidJUnitRunner reported **OK (6 tests)**: legacy/new JSON compatibility; first-letter pivot and inverse transforms across rotations/flips; static versus animated gradient pixels; rotated-layer hit testing; nine distinct visible clock faces; private image import preserving transparency and resizing 1600×800 to 1024×512 without changing the original.
- Standalone LockSession tests still pass all 12 assertions.
- Visually inspected the persistent canvas, separate Design/Lock screen tabs, add toolbar, layer strip, and empty-selection inspector. Fixed insufficient chip padding discovered during this check.
- Image segmentation is integrated with model availability/download checks, transparent PNG output, original restoration, and error handling. **Successful real-photo segmentation and first-use model download have not been verified end to end.** Test these on a Google Play services device with internet access; photos without a separable subject must leave the original intact.
- The six tests exercise renderer/state/import behavior, not every Activity control or the complete document-picker/segmentation UI. Physical-device font rendering, editor keyboard/rotation behavior, and full lock/unlock acceptance remain required. The lock service was not changed in this revision.

Run emulator tests after building:

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb install -r app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk
adb shell am instrument -w com.gv.afterglow.test/androidx.test.runner.AndroidJUnitRunner
```

## Previous lock-screen verification

Validated on 2026-09-06:

- `JAVA_HOME=/home/gv/.jdks/corretto-21.0.5 ANDROID_HOME=/home/gv/Android/Sdk ./gradlew assembleDebug lintDebug` passed using Gradle 8.12.1, AGP 8.10.1, compile SDK 36, and target SDK 35.
- Lint completed with zero errors and 14 warnings (version recommendations, drawing allocations, resource/internationalization and compatibility hints). Compilation notes deprecated Android APIs; passing lint is not a battery or physical-device certification.
- `tests/LockSessionTest.java`: 12 assertions covering lock gating, enabling from the editor, tap dismissal, unlock, disabling, pocket gating, re-arming on the next lock, timeout wake-loop prevention, and rejected system lock actions.
- The APK installed over the previous version on the API 36.1 emulator (`emulator-5554`). A temporary PIN was configured for native authentication checks.
- Power-button lock created a visible `TYPE_ACCESSIBILITY_OVERLAY` window titled `Afterglow locked display`; the bounded wake pulse released after 500 ms.
- After allowing the screen wake transition to finish, one tap removed that window while Android keyguard remained `showing=true, secure=true`.
- Native PIN entry changed keyguard to `showing=false`; Android Settings became the resumed activity with no Afterglow overlay.
- The final target-35 APK repeated that complete lock/tap/native-PIN/unlock flow. The 30-second timeout removed the window and left `mWakefulness=Asleep` after a further 35-second observation, without a wake loop. The next lock cycle showed the design again.
- Added custom text `Stay curious` and a moon sticker through the UI. Selected the digital clock in the layer list and removed it. The JSON persisted both added layers and clock removal across an APK reinstall and activity relaunch.
- Dragged the custom text upward on the canvas; its saved normalized Y position changed from 0.45 to 0.306.
- Switching Show after locking off left the next power-button lock asleep with no overlay. Removed the temporary emulator PIN and restored accessibility to its original disabled state after testing.
- The document picker, style controls, and layer order controls compile; they have not all received automated UI coverage.
- Enabled Gradient color transition for `Stay curious`, opened the visual picker (swatches plus hue/saturation/brightness sliders), selected a swatch, and confirmed `gradient=true` plus `gradientStart` persisted in the layout JSON. The picker contains no color-code input.
- The selected layer's canvas renders a red × delete handle; the editor's properties panel no longer contains a Remove layer button. Tapping the handle in the emulator removed `Stay curious` and persisted its absence from the updated layer JSON.

Run the policy tests without an emulator:

```sh
javac -d /tmp/afterglow-policy-tests \
  app/src/main/java/com/gv/afterglow/LockSession.java tests/LockSessionTest.java
java -cp /tmp/afterglow-policy-tests LockSessionTest
```

Physical-device acceptance checks still required:

1. Install, enable the accessibility service, and enable Show after locking. Lock from the launcher and from another app; tap, authenticate, and verify those apps work normally.
2. Test PIN, fingerprint, and face unlock; rapid power-button presses; calls and alarms; reboot; service disable; and the OEM's background restrictions.
3. Cover/uncover the proximity sensor, verify the display remains off in a pocket, and measure battery use and luminance on the actual OLED panel.
4. Exercise transparent-image import, long/multiline text, dragging, font/color/size controls, layer ordering, and deletion on the target phone.

`preview-gscreen.png` is the current gScreen editor preview. `preview-editor-v2.png` and `preview-dashboard.png` are historical screenshots and do not represent the current editor. `instructions.md` is the broader specification; see README's coverage section for unimplemented modules.

## Afterglow 2.5 (2026-09-11)

- Afterglow and GV Clock Widgets assembleDebug, lintDebug and Android test APK builds passed after extracting their common bike renderer. Kotlin runtime versions are aligned through the 1.8.22 BOM to resolve the core/ML Kit transitive dependency conflict.
- All 13 Afterglow instrumentation tests passed on API 36.1. New coverage verifies fixed-width height stretching, independent hour/minute offsets, positive/negative spacing, default compatibility and persistence, six saved bike face names, bounds and composited brightness. Existing subject occlusion tests also passed.
- All four clock-widget regression tests passed using the shared renderer, including exact-minute and left-hour placement across all six bikes.
- In the running Afterglow UI, changed Depth height to 159%, hours to −9%, minutes to +6% and spacing to −4%; visually confirmed the taller, vertically offset composition. Selected Bike · Cruiser from Custom's clock chooser and inspected the rendered editor layer.
- `afterglow-v2.5.apk` signature verification passed. Physical keyguard/OEM AOD and launcher behavior were not retested.

## Afterglow 2.6 (2026-09-11)

- Afterglow build, lint and test-APK build passed. All 15 emulator instrumentation tests passed, including every minute's increasing photo-fill area, exact 1%/100% endpoints, five distinct sky textures, four graphical battery styles at empty/half/full, live ring alpha progression, and date-scale serialization. Existing Depth, layer, brightness and bike checks remain passing.
- Visually inspected all five generated Horizon faces and battery designs at 0/50/100 on black. Selected Horizon Sunrise and Liquid capsule through the running app's clock and information pickers.
- Clock-widget regression suite rerun because embedded bike date sizing extends the shared renderer with a backward-compatible default.
- Physical OEM AOD/keyguard and long-duration battery update behavior remain unverified. Generated landscape textures are visual themes, not astronomical calculations.
