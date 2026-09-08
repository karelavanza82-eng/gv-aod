# Minimalist Charging Screensaver / AOD UI Specification

This document provides a detailed breakdown of the Always-On Display (AOD) charging screensaver UI, along with a production-ready prompt and architectural guidelines to instruct Codex (or any AI coding assistant) to build it.

---

## 1. Visual & Layout Breakdown

### Background & Canvas
- **Background Color:** True OLED black (`#000000`) to minimize power consumption.
- **Orientation:** Vertical / Portrait (mobile screen ratio, typically 9:19.5 or 9:20).
- **Alignment Bias:** Content is right-aligned toward the right edge of the screen, keeping the center-left empty and clean.

---

### Vertical Progress Gauge
- **Position:** Right rail, positioned roughly 88% to 92% across screen width, extending vertically from near the top margin down to the lower quadrant.
- **Bar Dimensions:** Slim track width (~3px to 4px), rounded caps (`border-radius: 9999px`).
- **Direction:** Fills from **bottom to top**.
- **Segments:**
  - **Active Fill (Current Level):** Soft pastel pink / lilac-tinted white (`#F3E8EE` or `#F7E4EE`). Extends up to the current battery percentage (e.g., 53%).
  - **Inactive Track (Remaining):** Muted slate gray (`#38383C`). Extends from current level to the 100% mark.
  - **Tick Dividers / Notches:** Small horizontal tick marks or subtle gaps in the vertical rail marking key thresholds (specifically at **80%** and **100%**).

---

### Typography & Data Elements

#### 1. Hero Percentage (Current Level)
- **Content:** Current battery level numeral (e.g., `53`) with a smaller `%` symbol.
- **Position:** Lower-right quadrant, placed directly to the left of the active vertical gauge.
- **Typography:**
  - Extremely tall, condensed, tubular/rounded-line sans-serif (similar to stylized DIN Condensed, Bebas Neue, or custom rounded outline SVG).
  - Prominent vertical scale (~120px to 160px height).
  - Color: Matching active track pastel lilac (`#F3E8EE`).
  - The `%` glyph is scaled down (~25–30% size of the numerals) and anchored to the bottom-right base of the numbers.

#### 2. Milestone Indicators (Milestone Targets)
- **Position:** Aligned immediately to the left of the vertical bar at their respective notch elevations.
- **Top Milestone (100%):**
  - Text: `100%`
  - Subtext: `57m` (estimated time to full)
  - Style: Clean, condensed, muted off-white/gray (`#A0A0A5`), right-aligned toward the bar.
- **Intermediate Milestone (80%):**
  - Text: `80%`
  - Subtext: `21m` (estimated time to reach 80%)
  - Style: Matches the 100% marker in styling and right-alignment.

#### 3. Status Footer
- **Position:** Bottom right or bottom center, docked near the bottom edge.
- **Content:**
  - Current Clock: `16:08` (Medium weight, ~14–16px, off-white).
  - Charging State: `Fast charging` (Regular weight, ~12–13px, muted gray `#B0B0B5`).

---

## 2. Copy-Paste Prompt for Codex / AI Assistant

```markdown
Create a responsive, standalone minimalist charging screensaver / Always-On Display (AOD) component using HTML, modern CSS, and vanilla JavaScript (or React + Tailwind).

### Design Specifications:
1. **Canvas & Theme:**
   - Solid pure black background (`#000000`). Fullscreen viewport (100vw, 100vh).
   - Clean, modern, high-contrast minimalist aesthetic.

2. **Vertical Progress Meter:**
   - A slim vertical progress line (3px to 4px wide) positioned vertically along the right side (~88% of screen width).
   - The meter fills upward from bottom to top based on a `batteryLevel` state variable (default: 53).
   - Filled track color: Soft pastel lilac / pinkish-white (`#F3E8EE`).
   - Unfilled track color: Muted dark gray (`#3A3A3E`).
   - Include distinct notch markers or subtle segment breaks at the 80% and 100% levels.

3. **Milestone Indicators:**
   - At the 100% level notch (left of the bar): Display `100%` with `57m` directly below it in compact, dim gray sans-serif text.
   - At the 80% level notch (left of the bar): Display `80%` with `21m` directly below it in the same compact, dim gray style.

4. **Main Hero Level:**
   - Large hero display showing current battery percentage (`53%`).
   - Positioned in the lower-right area, directly beside the active progress bar.
   - Use an ultra-tall, condensed, tubular/rounded font style (or SVG path representation) in pastel lilac (`#F3E8EE`).
   - The `%` symbol should be smaller and sit at the bottom-right baseline of the digits.

5. **Footer / Clock:**
   - Positioned at the bottom:
     - Digital clock (`16:08`) updating with actual system time.
     - Subtitle label: `Fast charging`.

6. **Interactivity & State:**
   - Allow testing dynamic values: Provide an easy configuration object or props (`batteryLevel`, `timeTo80`, `timeTo100`, `chargingStatus`).
   - Animate the vertical bar fill and number count-up smoothly on load using CSS transitions.
```

---

## 3. Recommended Technical Implementation Stack
- **HTML5 Canvas or SVG:** Recommended for rendering the tall condensed numerals and precise meter coordinates with notch offsets.
- **CSS Flexbox / Absolute Positioning:** Use relative container positioning with absolute percentage-based offsets (`top: 20%`, `top: 47%`, `bottom: 15%`) to maintain scale across diverse mobile screen ratios.
- **Web Battery API (Optional Integration):** Can integrate `navigator.getBattery()` in supporting browsers to read live device charging state and percentages.
