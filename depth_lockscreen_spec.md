# Depth-Effect Lockscreen / Screensaver UI Specification

This specification documents the multi-layered depth-effect lockscreen layout (subject overlapping clock numerals with backdrop separation), user-controlled image ingestion with background removal integration, dynamic background generation, and an implementation prompt for Codex.

---

## 1. Visual Layer Breakdown (Z-Index Architecture)

The interface creates depth using a 5-layer stacking model:

| Layer | Name | Description | Z-Index |
| :--- | :--- | :--- | :--- |
| **Layer 0** | **Base Background** | Auto-generated wallpaper backdrop derived from the original uploaded image (blurred/dimmed natural background or palette gradient). | `z-index: 0` |
| **Layer 1** | **Base Clock Layer** | Full solid-fill giant numerals rendered behind the subject. | `z-index: 10` |
| **Layer 2** | **Clock Stroke Layer** | Hollow/outline-only clock rendering (white 2px stroke, transparent fill) to maintain digit readability where overlapped. | `z-index: 15` |
| **Layer 3** | **Foreground Subject** | Transparent cutout of the subject (e.g., blue parrot) processed by the background remover. Scalable and repositionable. | `z-index: 20` |
| **Layer 4** | **Date & System Overlays** | Floating date text (`6/8 Thu`) and bottom corner shortcuts (Flashlight, Camera) floating above all imagery. | `z-index: 30` |

---

## 2. Clock Typography & Scale Specifications

- **Visual Style:** Massive, condensed, sans-serif headline display with flat-cut terminals and sharp angular joints.
- **Font Candidates:**
  - **Oswald (Bold / Heavy 700)**
  - **Bebas Neue**
  - **Anton**
  - **Tungsten / Impact**
- **Sizing & Positioning:**
  - **Font Size:** `clamp(140px, 32vw, 240px)` or roughly 35% to 42% of total viewport height.
  - **Letter Spacing:** Extremely tight (`tracking-tighter` / `-0.04em` to `-0.06em`).
  - **Horizontal Alignment:** Centered or spanning across the upper 55% of the viewport.
  - **Color:** Crisp off-white (`#F5F5F7`).
- **Depth Occlusion Mechanism:**
  - Layer 1 renders the filled text (`fill: #F5F5F7;`).
  - Layer 2 renders an outline (`-webkit-text-stroke: 2px rgba(255,255,255,0.85); color: transparent;`) sitting in front of or directly beneath the subject cutout edge.

---

## 3. Image Processing & Dynamic Background Generation

### Pipeline Workflow
1. **User Upload:** User selects an arbitrary photo via standard file input.
2. **Background Removal Hook:**
   - The file is passed to the existing background removal pipeline.
   - Output: PNG blob with alpha transparency (`foregroundCutoutUrl`).
3. **Automatic Backdrop Generation:**
   - The original image (or an extracted ambient canvas) serves as the background behind the clock.
   - **Pre-processing Options:**
     - **Option A (Natural Context Blur):** Original image scaled to `cover`, blurred (`filter: blur(12px) brightness(0.65)`), ensuring high contrast with the white clock numerals.
     - **Option B (Dominant Palette Generation):** Extract dominant colors from the subject (e.g., deep foliage green `#082116`, deep shadow teal `#041210`) to build a dark radial or vertical gradient (`radial-gradient(circle at 50% 30%, #0d3824, #020805)`).
4. **Subject Positioning & Transform:**
   - Subject cutout is placed inside an interactive bounding box or transform container.
   - User controls:
     - **Scale Slider:** `scale(0.5)` to `scale(2.0)`.
     - **Position (Pan / Offset):** `translate(x, y)` via drag-and-drop or X/Y range sliders.

---

## 4. Overlay & System Controls

- **Date Widget:**
  - Placed at the lower-middle portion of the screen, floating over the subject's body: `6/8 Thu`.
  - Font: Clean, medium sans-serif (Inter / Roboto), size `14px`, color `rgba(255, 255, 255, 0.85)`.
- **Corner Action Buttons:**
  - Bottom-Left: Flashlight icon inside a circular translucent glass button (`background: rgba(255,255,255,0.18); backdrop-filter: blur(10px); border-radius: 50%;`).
  - Bottom-Right: Camera icon inside an identical circular translucent button.

---

## 5. Copy-Paste Prompt for Codex / AI Assistant

```markdown
Build a depth-effect lockscreen/screensaver web application using HTML, CSS, and modern JavaScript (or React + Tailwind CSS).

### Visual Architecture:
1. **Layer 0 (Background):**
   - Automatically generated from the uploaded image.
   - Apply a deep vignette, dark brightness reduction, and optional background blur (or dark ambient radial gradient matching dominant image colors) so white clock numbers pop.
2. **Layer 1 (Clock Base):**
   - Giant 4-digit display (e.g., "11 31" or stacked/condensed format).
   - Font: Ultra-bold condensed sans-serif (Oswald, Bebas Neue, or Anton).
   - Size: ~38vh tall, tight letter-spacing (-0.05em), color: #F5F5F7.
3. **Layer 2 (Foreground Subject):**
   - Renders the transparent cutout produced by the background remover.
   - Layered in front of the clock numerals to create a 3D depth overlap effect.
4. **Layer 3 (Clock Outline - Optional Depth Hint):**
   - A stroke-only layer (-webkit-text-stroke: 1.5px rgba(255,255,255,0.7)) positioned above the subject edges or rendered dynamically to keep the covered digit readable.
5. **Layer 4 (Overlays):**
   - Centered Date: "6/8 Thu" in clean 14px white sans-serif.
   - Bottom Bar: Circular translucent frosted glass buttons for Flashlight (bottom-left) and Camera (bottom-right).

### Upload & Customization Requirements:
1. **Image Upload & Background Removal:**
   - File input accepts user images.
   - Hook into a background removal function: `async function removeBackground(file): Promise<string>` (provide a mock implementation that defaults to the cutout, but accepts a real API/WASM integration).
2. **Auto-Generated Backdrop:**
   - Automatically generate the Layer 0 backdrop using the raw uploaded image with CSS filters (`brightness(0.6) blur(8px)`) or an extracted color gradient.
3. **Foreground Image Manipulation:**
   - Provide interactive controls (or floating sliders drawer):
     - Scale slider (0.5x to 2.5x).
     - Position controls (drag-and-drop to pan, or X / Y sliders).
4. **Clock Customization:**
   - Color picker for clock numerals.
   - Font selector dropdown (Oswald, Bebas Neue, Anton, Impact).
   - Font size slider and vertical offset slider.
5. **Real-time Clock:**
   - Live system time updating every second (displaying HH and MM).
```

## Implemented composition controls (Afterglow 2.5)

- `depth_clock_height`: 50–200%, default 100. Apply Canvas scale `(1, height/100)` around each group's position; text size and horizontal scale remain unchanged.
- `depth_hour_offset`, `depth_minute_offset`: −30…30, default 0. Add the corresponding percentage of canvas height to `depth_clock_y` independently.
- `depth_clock_spacing`: −30…30, default 0. Hour center = `width * (0.27 - spacing/200)`; minute center = `width * (0.73 + spacing/200)`. Positive spreads the groups; negative closes the gap.
- Apply the same digit geometry before/after the subject compositing step, retaining minute → subject → hour order.
- Reset composition restores scale 100, position 35, height 100, both offsets 0 and spacing 0.
