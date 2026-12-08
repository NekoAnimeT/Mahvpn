# MahVPN Design System

MahVPN uses a quiet, modern visual language: warm neutrals, a restrained sage accent, clear typography and soft outlines. Both system-selected light and dark themes are supported. No neon, electronic glows, or decorative particles.

`ui/theme/Theme.kt` is the source of truth for color tokens. Primary action surfaces and readable text use theme-aware colors. Motion provides feedback on a press, status change, and ongoing connection; it is never required to understand the interface. The home screen scrolls on smaller displays and cards retain clear labels in both themes.

The dashboard shows only available service data. Traffic totals cover the current session, and the exit-IP check is performed through the app's local proxy, not as proof that every other app is tunneled. Pausing closes the tunnel and resets session statistics.
