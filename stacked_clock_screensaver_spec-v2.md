# Minimalist Stacked-Clock Screensaver / Lockscreen UI Specification (Customizable)

This document breaks down the visual elements, typography, and layout of the minimalist stacked-clock lockscreen/screensaver, featuring user-customizable color themes, typography controls, and live telemetry toggles.

---

## 1. Visual & Layout Breakdown

### Canvas & Theme System
- **Default Palette (Mint & Teal Duo):**
  - Background Color: `#A2E5E2` (Soft seafoam pastel)
  - Primary Foreground Accent: `#0C6277` (Deep petrol teal)
- **Customizable Theming Structure:**
  - All visual tokens are driven by CSS variables or customizable state props:
    - `--bg-color`: Canvas background fill.
    - `--accent-color`: Digits, icons, and text elements.
    - `--dim-accent`: Optional reduced-opacity accent for metadata/footer (or `opacity: 0.8`).
- **Layout Orientation:** Centered vertical portrait orientation (mobile aspect ratio 9:19.5 or 9:20, responsive to fullscreen desktop preview).

---

### Hero Element: Stacked Digital Clock
- **Position:** Vertically centered, positioned in the upper-middle quadrant.
- **Format:** 2x2 stacked grid (Hours on top, Minutes on bottom).
  - Row 1: `12` (Hours)
  - Row 2: `21` (Minutes)
- **Typography & Geometry:**
  - Ultra-bold, geometric display font (e.g., *Rubik Mono One*, *Dela Gothic One*, *Titan One*, or Android Material You style chunky SVG numerals).
  - Configurable negative line-height / vertical gap so users can adjust how tightly the digits interlock.

---

### Secondary Info Widget: Date & Weather
- **Position:** Centered horizontally in the lower third, stacked directly below the clock.
- **Components:**
  - **Date Row:** Outline calendar icon + customizable date string (e.g., `THU 20`).
  - **Weather Row:** Weather vector icon (sun, cloudy, rain) + temperature string (e.g., `80°`).
  - Font: Clean, modern sans-serif with matching customizable accent color.

---

### Charging Status Footer
- **Position:** Centered horizontally, docked near the bottom margin.
- **Content:** Battery percentage, charging status, and completion time (e.g., `72% • Fast charging • Full by 1:00 PM`).
- **Customization:** Toggleable visibility, editable text templates, and battery source selector (live Web Battery API or manual mock values).

---

## 2. Interactive Customization Features for Users

To make the screensaver fully customizable, provide an unobtrusive floating settings drawer / modal (toggled via a gear icon or long-press / double-click):

1. **Color Pickers & Preset Themes:**
   - Native `<input type="color">` pickers for:
     - **Background Color** (`--bg-color`)
     - **Accent / Clock Color** (`--accent-color`)
   - Built-in One-Click Presets:
     - **Mint Teal (Default):** `#A2E5E2` bg / `#0C6277` text
     - **OLED Stealth:** `#000000` bg / `#F3E8EE` text
     - **Solar Amber:** `#1A1816` bg / `#FF9E2C` text
     - **Lavender Mist:** `#E8E2F2` bg / `#463863` text
     - **Matcha Cream:** `#E7EEDD` bg / `#2E4A28` text
     - **Cyber Neon:** `#0F1016` bg / `#00FFA3` text

2. **Typography & Spacing Controls:**
   - Font family dropdown (*Rubik Mono One*, *Dela Gothic One*, *Titan One*, *Inter Heavy*).
   - Clock size slider (`clamp(...)` or scale slider 0.8x to 1.4x).
   - Vertical digit interlocking slider (row gap from -20px to +10px).

3. **Display Toggles:**
   - Show/Hide Date
   - Show/Hide Weather
   - Show/Hide Bottom Charging Status Footer
   - 12-hour vs. 24-hour time toggle
   - Temperature unit toggle (°C / °F)

4. **Persistence:**
   - Save user selections to `localStorage` so custom themes persist across reloads.

---

## 3. Copy-Paste Prompt for Codex / AI Assistant

```markdown
Build a responsive fullscreen lockscreen/screensaver web application using HTML, CSS (or Tailwind CSS), and modern JavaScript, featuring full user customization controls.

### 1. Core Visuals & Layout:
- **Hero Stacked Clock:**
  - 2-line digital clock with hours stacked vertically above minutes (e.g., "12" on line 1, "21" on line 2).
  - Ultra-heavy, chunky, geometric display font with tight line-spacing so the numbers sit compactly together.
  - Automatically updates in real time using the device clock.
- **Date & Weather Stack:**
  - Centered below the clock.
  - Row 1: Calendar vector icon + uppercase date (e.g., "THU 20").
  - Row 2: Weather icon + temperature (e.g., "80°").
- **Status Footer:**
  - Anchored at bottom center: "72% • Fast charging • Full by 1:00 PM".

### 2. User Customization & Theme Drawer:
- Add a subtle floating settings button (e.g., gear icon in top corner, which auto-hides after 3 seconds of inactivity).
- Clicking the button opens a clean slide-over customization drawer containing:
  1. **Color Customizer:**
     - Color inputs for Background Color and Clock/Accent Color.
     - Preset theme buttons:
       - Default Seafoam (`#A2E5E2` / `#0C6277`)
       - OLED Monochrome (`#000000` / `#F3E8EE`)
       - Solar Amber (`#1C1917` / `#F59E0B`)
       - Lavender Dream (`#E9E5F5` / `#4C3B71`)
       - Matcha Forest (`#E8EFE2` / `#2D4B2D`)
     - Real-time CSS variable updates (`--bg-color`, `--accent-color`).
  2. **Font & Size Controls:**
     - Select dropdown for clock font family (load Google Fonts dynamically: Rubik Mono One, Dela Gothic One, Titan One).
     - Slider for clock scale / vertical gap spacing.
  3. **Toggles:**
     - 12-hour / 24-hour format switch.
     - Toggle visibility for Date, Weather, and Battery Footer.
     - Toggle °C / °F.
     - Mock input fields to edit battery percentage and charging status text.
  4. **State Persistence:**
     - Automatically persist all customization settings in `localStorage`.

### 3. Architecture & Quality:
- Ensure the layout is responsive: center-locks neatly on mobile screens (9:19.5) and stays properly proportioned on desktop fullscreen screensaver mode.
- Use zero external CSS frameworks if possible, or use standard Tailwind CSS.
- Include smooth transitions when colors change.
```

---

## 4. Technical Implementation Notes
- **CSS Custom Properties Implementation:**
  ```css
  :root {
    --bg-color: #A2E5E2;
    --accent-color: #0C6277;
    --clock-gap: -0.15em;
  }
  body {
    background-color: var(--bg-color);
    color: var(--accent-color);
    transition: background-color 0.3s ease, color 0.3s ease;
  }
  ```
- **Web Battery API (Optional Auto-detection):**
  ```javascript
  if ('getBattery' in navigator) {
    navigator.getBattery().then(battery => {
      const updateBattery = () => {
        const level = Math.round(battery.level * 100);
        const status = battery.charging ? 'Charging' : 'Discharging';
        document.getElementById('battery-text').innerText = `${level}% • ${status}`;
      };
      updateBattery();
      battery.addEventListener('levelchange', updateBattery);
      battery.addEventListener('chargingchange', updateBattery);
    });
  }
  ```
