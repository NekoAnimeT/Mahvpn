# Changelog

## 1.0.0 — Premium Redesign (Heavy Update)

### Design System
- Complete switch to ultra-modern dark theme (deep charcoal, soft elevated surfaces)
- New refined color palette — muted sage accent, no neon, no electronic glow
- Soft glass-style cards with deeper, more premium shadows
- Improved spacing, hierarchy and visual rhythm throughout

### Animations
- Completely rewritten PowerDial with:
  - Soft breathing halo
  - Slowly rotating dashed accent ring
  - Secondary inner ring
  - Elegant particle burst on connect
  - Spring-based scale feedback
- Smoother status transitions
- Refined bottom navigation selection animation

### UI / UX
- Removed all emoji usage (country codes only)
- Cleaner server cards and summary card
- Polished empty / loading / error states
- Better contrast and readability in dark mode
- Floating soft bottom navigation bar

### Architecture
- New modular UI components package:
  - `ui/components/PowerDial.kt`
  - `ui/components/GlassCard.kt`
  - `ui/components/BottomNav.kt`
  - `ui/components/Helpers.kt`
- Cleaner separation of design tokens in Theme.kt

### Other
- Version bumped to 1.0.0
- Updated README with design philosophy
- Launcher background updated to match dark theme

## 0.9.0
- Previous release with light/porcelain theme experiments
