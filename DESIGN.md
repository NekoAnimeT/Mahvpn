# MahVPN Design System

## Philosophy
Ultra-modern, calm, luxurious. The interface should feel expensive and trustworthy
without ever shouting. No neon, no cyberpunk, no electronic glow effects.

## Color Tokens

Iranian dual theme (v2): light limestone/marble and dark lapis night.
These mirror `ui/theme/Theme.kt`, the source of truth.

| Token        | Dark      | Light     | Usage                          |
|--------------|-----------|-----------|--------------------------------|
| Background   | #12151C   | #F7F4EF   | App background (lapis/limestone) |
| Surface      | #1B202B   | #FFFFFF   | Elevated cards                 |
| Primary      | #2DD4BF   | #0F766E   | Primary actions, connected (turquoise) |
| Secondary    | #D97706   | #B45309   | Accents (gold/terracotta)     |

## Motion
- Prefer spring animations for interactive feedback
- Long, slow, almost meditative rings for the connection dial
- Particle effects only on meaningful state changes (connect)
- Never bounce aggressively or use exaggerated easing

## Typography
Vazirmatn (bundled). Clean geometric Persian typeface.
Keep hierarchy strict: titles medium weight, body regular, labels small.

## Do / Don't
- Do: soft depth, precise spacing, quiet elegance
- Don't: neon, glow, emojis, cartoon icons, busy backgrounds
