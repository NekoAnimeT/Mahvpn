# Animation Design Notes — MahVPN 1.0

## Connection Dial (PowerDial)

### States
1. **Disconnected**
   - Button slightly smaller (scale 0.97)
   - Dashed ring rotates very slowly with low opacity
   - Soft static outer ring
   - No particles

2. **Connecting / Connected**
   - Button springs to full size
   - Accent color intensifies on the dashed ring
   - Breathing halo gently expands and contracts (3.2s cycle)
   - One-shot particle burst expands outward and fades (2.2s)

### Motion Principles
- Prefer long durations for ambient motion (rings: 48s full rotation)
- Interactive feedback uses spring physics (medium-low stiffness)
- Particle burst uses easeOutQuad so it feels like energy leaving the center
- Never use bounce or overshoot on the dial itself — it must feel solid

## Bottom Navigation
- Selected item scales gently (1.05) with spring
- Background pill appears under the icon
- Color transition is animated (accent ↔ faint)

## Cards
- Pressed state scales to 0.985 with medium-low spring
- Selected server receives a stronger accent border

## Status Text
- AnimatedContent with fade + slight vertical slide
- 450ms enter, 200ms exit

These choices keep the interface feeling calm, premium and intentional.
