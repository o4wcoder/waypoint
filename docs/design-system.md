---
name: "Waypoint — Terracotta & Slate"
description: "A warm, tactile Material-inspired design system for Waypoint using terracotta primary actions, slate-blue accents, and tonal surface containers without dividers."
---

## Overview

**Waypoint — Terracotta & Slate** is designed for a fast, distraction-free Android todo list experience. Built on warm terracotta tones, cool slate-blue accents, and soft stone-tinted surfaces, it replaces harsh hairline dividers with distinct, rounded tonal containers that give every list and task physical clarity.

- **Brand Personality:** Warm, grounded, tactile, and uncluttered.
- **Target Audience:** Everyday Android users organizing personal errands, work tasks, and quick voice-captured reminders.
- **Design Style:** Modern Material-inspired minimalism with tonal layering (`surface` to `surface-container`) and generous touch targets.

## Colors

The palette is anchored by a warm **Terracotta** primary (`#932C17`) for primary actions, checkboxes, and floating action buttons, paired with cool **Slate Blue** secondary accents (`#3D627C`), warm alabaster surfaces (`#FFF8F5`), and subtle stone-tinted containers (`#F5ECE7`) so task cards stand apart from the background without borders or dividers.

```yaml
colors:
  light:
    primary: "#932C17"
    on-primary: "#FFFFFF"
    primary-container: "#B4432C"
    on-primary-container: "#FFE2DC"
    secondary: "#3D627C"
    on-secondary: "#FFFFFF"
    secondary-container: "#B9DFFD"
    on-secondary-container: "#3E637D"
    tertiary: "#005869"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#007288"
    on-tertiary-container: "#C1EFFF"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FFF8F5"
    on-background: "#1E1B18"
    surface: "#FFF8F5"
    surface-dim: "#E1D8D3"
    surface-bright: "#FFF8F5"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#FBF2ED"
    surface-container: "#F5ECE7"
    surface-container-high: "#EFE6E1"
    surface-container-highest: "#E9E1DC"
    on-surface: "#1E1B18"
    surface-variant: "#FCDBD5"
    on-surface-variant: "#58423D"
    outline: "#8B716C"
    outline-variant: "#DFC0B9"
    inverse-surface: "#34302C"
    inverse-on-surface: "#F8EFEA"
    inverse-primary: "#FFB4A4"
  dark:
    primary: "#FFB4A4"
    on-primary: "#640D00"
    primary-container: "#B4432C"
    on-primary-container: "#FFE2DC"
    secondary: "#A6CBE9"
    on-secondary: "#06344C"
    secondary-container: "#274D66"
    on-secondary-container: "#98BDDA"
    tertiary: "#80D2EB"
    on-tertiary: "#003641"
    tertiary-container: "#007288"
    on-tertiary-container: "#C1EFFF"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#161310"
    on-background: "#E9E1DC"
    surface: "#161310"
    surface-dim: "#161310"
    surface-bright: "#3D3835"
    surface-container-lowest: "#110E0B"
    surface-container-low: "#1E1B18"
    surface-container: "#231F1C"
    surface-container-high: "#2D2926"
    surface-container-highest: "#383431"
    on-surface: "#E9E1DC"
    surface-variant: "#58423D"
    on-surface-variant: "#DFC0B9"
    outline: "#A68A85"
    outline-variant: "#58423D"
    inverse-surface: "#E9E1DC"
    inverse-on-surface: "#34302C"
    inverse-primary: "#A73923"
```

## Typography

**Wix Madefor Display** gives screen titles and list headers a clean geometric presence, while **Instrument Sans** keeps task titles, button labels, and dialog text crisp and effortlessly scannable on mobile viewports. **Spline Sans Mono** is reserved for counts or keyboard shortcuts if needed.

```yaml
typography:
  headline-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 34px
    fontWeight: 700
    lineHeight: 40px
    letterSpacing: -0.5px
  headline-lg-mobile:
    fontFamily: "Wix Madefor Display"
    fontSize: 28px
    fontWeight: 700
    lineHeight: 34px
    letterSpacing: -0.4px
  headline-md:
    fontFamily: "Wix Madefor Display"
    fontSize: 22px
    fontWeight: 600
    lineHeight: 28px
    letterSpacing: -0.2px
  title-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 18px
    fontWeight: 600
    lineHeight: 24px
    letterSpacing: 0px
  title-md:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: 0px
  body-lg:
    fontFamily: "Instrument Sans"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0px
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0px
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 500
    lineHeight: 16px
    letterSpacing: 0.2px
  label-sm:
    fontFamily: "Spline Sans Mono"
    fontSize: 11px
    fontWeight: 500
    lineHeight: 14px
    letterSpacing: 0.3px
```

## Layout & Spacing

Designed mobile-first for a `390px` Android viewport using a single-column **Fluid Grid** with `16px` horizontal page margins and `12px` vertical gaps between list cards and task items. Every spacing value follows a `4px` base grid.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 32px
  page-margin: 16px
```

## Elevation & Depth

Hierarchy relies on **Tonal Layers** rather than drop shadows or divider lines:
- The screen background sits on `surface` (`#FFF8F5`).
- Individual task items and list cards sit on `surface-container` (`#F5ECE7`) with **no dividers** between items, separated purely by `12px` gaps.
- Modal dialogs and floating action buttons step up to `surface-container-lowest` (`#FFFFFF`) or `primary` with a soft, diffused ambient shadow (`0 6px 20px rgba(0, 0, 0, 0.12)`) to signal interactive elevation above the list.

## Shapes

Soft, approachable rounded rectangles define the tactile Android feel. Task rows and list cards use `lg` (`16px`), modal popups use `xl` (`24px`), multi-line text boxes use `md` (`12px`), and action buttons or FABs use `lg` (`16px`) or `full` (`9999px`).

```yaml
rounded:
  sm: 6px
  DEFAULT: 12px
  md: 12px
  lg: 16px
  xl: 24px
  full: 9999px
```

## Motion & Micro-interaction

Interactions feel immediate and tactile. Checkbox toggles and button presses respond in `120ms`, while the Add Task popup enters with a smooth deceleration curve in `220ms` and exits cleanly in `150ms`.

```yaml
motion:
  state-change:
    duration: 120ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 220ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-exit:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 1, 1)
```

## Voice & Content Strategy

- **Tone of voice:** Crisp, helpful, and direct. No filler words or exclamation marks.
- **Capitalisation:** Sentence case for task titles, list names, and input placeholders; concise action verbs for buttons (`Add`, `Cancel`, `New list`).
- **Terminology:** Always use "List" for collections and "Task" (or "item") for individual todos.
- **Button and action labels:** Short and unmistakable (`New list`, `Cancel`, `Add`).

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Checkbox** → `@components/checkbox.html` — `checkbox-standard`, `checkbox-group`
- **Input Field** → `@components/input-field.html` — `input-field-text`, `input-field-icon`
- **Modal** → `@components/modal.html` — `modal-standard`, `modal-alert`, `modal-drawer`
