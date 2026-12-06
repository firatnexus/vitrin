# Vitrin — Design system: "Warm Gallery"

Vitrin is a personal app store. The apps are the exhibits; the store is the gallery around them.
The UI must feel hand-made and editorial, not like a developer dashboard. It must also look
nothing like the earlier dark, Linear-style GitHub Actions app.

## Research and candidates

Sources visited: [refero.design/styles](https://refero.design/styles),
[styles.refero.design](https://styles.refero.design), [prompt-motion.com](https://prompt-motion.com).

| Candidate | What it offers | Why / why not for Vitrin |
|---|---|---|
| **Intercom — "Warm cream editorial"** ([Refero](https://styles.refero.design/style/12255b63-e506-4bc1-a4cd-d05487de32f3)) | Cream canvas, near-black ink, large serif display type, one warm accent, flat tonal surfaces, no heavy shadows. | Editorial magazine feel fits a "Bugün / Today" home. Warm neutrals let every app's own icon color carry the page. **Chosen as base.** |
| **Caldera — "Forge fire on warm limestone"** ([Refero](https://styles.refero.design/style/fe8cdcf9-c850-4d52-be07-5ad269bf9ebf)) | Limestone neutrals, fire-orange accent, very large radii, pill controls. | Big soft radii and pills make touch targets feel physical and premium. **Borrowed: radii, pill buttons, vermilion brand.** Its saturated full-bleed orange would fight per-app accents, so rejected as a whole. |
| **teenage engineering — "Industrial catalogue"** ([Refero](https://styles.refero.design/style/aecf9dda-5cba-4dc7-9e73-59b65d895cdf)) | Monospace labels, catalogue numbering, hairlines, product-as-hero. | Great "catalogue" metaphor. Too austere/grey as a full system. **Borrowed: mono uppercase kickers, numbered steps, hairline facts row.** |
| Wise ([Refero](https://styles.refero.design/style/367c0c6e-73a7-441c-a8ff-91d139ac60dc)) — looked at, not shortlisted | Bright green, heavy bold sans. | Too brand-loud and fintech; looked at and dropped. |

Motion reference: Prompt Motion, "Shape morphing through UI states"
([prompt-motion.com](https://prompt-motion.com/twoclipping-5cba86)) — one continuous shape morphs between
states with springs and a tiny overshoot; indicators move with two edges on different springs.
Vitrin's action button (Get → progress ring → Install → Open) and tab indicator follow this idea.

**Decision:** Warm Gallery = Intercom's warm editorial base + Caldera's radii/pills + teenage
engineering's mono labels. The neutral "stage" is warm; the **accent of each screen comes from the
app's icon** (Palette), so the store never has one dominant UI color.

Difference from the earlier Actions app: light-first warm paper instead of cold dark slate,
serif display type instead of geometric sans, large rounded tiles/pills instead of dense lists with
1px borders, per-app colour instead of one blue/violet accent, no list-of-cards layout.

## Color

| Token | Light | Dark | Use |
|---|---|---|---|
| canvas | `#F5F0E6` | `#14120E` | Screen background (paper) |
| surface | `#FFFCF6` | `#1D1A15` | Tiles, sheets, dialogs |
| surfaceAlt | `#EBE4D7` | `#29251E` | Skeletons, segmented track, chips |
| hairline | `#DCD3C3` | `#38322A` | Dividers, outlines |
| ink | `#17140F` | `#F3EDE2` | Primary text, filled buttons |
| ink2 | `#4A443B` | `#C6BDAE` | Body text |
| ink3 | `#857D70` | `#8E8678` | Meta, captions |
| brand (vermilion) | `#E0482B` | `#F0603F` | Brand, badges, "New" tag, links |
| accent | from icon | from icon | Featured card wash, detail header, action button |

Accent extraction: `Palette` vibrant → dark-vibrant → dominant → muted swatch, then HSL saturation
clamped to 0.32–0.85 and lightness to 0.36–0.56 so it works as a card colour in both themes. Before an APK is downloaded, the accent comes from a stable hash of
the repository name, picked from a small curated hue list (same hue as the letter icon).

## Typography

| Style | Font | Size / line | Notes |
|---|---|---|---|
| display | Instrument Serif | 56 / 56 sp | "Bugün", featured title |
| headline | Instrument Serif | 40 / 42 | Screen titles, detail title |
| title | Instrument Serif | 28 / 32 | Section titles |
| titleSmall | Instrument Serif | 22 / 26 | Dialog titles, tile titles |
| subtitle | Instrument Sans | 16 sp, w600 | Row titles |
| body | Instrument Sans | 15 / 23 | Release notes, explanations |
| bodySmall | Instrument Sans | 13 / 19 | Secondary text |
| button | Instrument Sans | 15 sp, w600 | Pills |
| label | JetBrains Mono | 11 sp, +0.12em, UPPERCASE | Kickers, tags, facts |
| mono | JetBrains Mono | 12 sp | Versions, sizes, hashes |

All fonts are bundled (SIL OFL, see `docs/OFL-*.txt`); nothing is downloaded at runtime.

## Spacing, radius, elevation

- Spacing scale: 4 / 8 / 12 / 16 / 24 / 32 dp; section gap 44 dp; screen gutter 24 dp.
- Radius: chips & buttons = pill; tiles 22 dp; featured/large cards 30 dp; screenshots 20 dp;
  app icons 27% of their size (squircle-ish).
- Shadows: **none.** Depth comes from tonal surfaces (canvas → surface → surfaceAlt) and the accent
  wash. This keeps the paper look and is cheap to render.

## Motion

| Name | Spec | Use |
|---|---|---|
| settle | spring(damping 0.86, stiffness 380) | Most layout/position changes |
| morph | spring(0.68, 520) | Action button shape (tiny overshoot) |
| glide | spring(0.9, MediumLow) | Shared element bounds, collapsing header |
| tab indicator | leading edge spring(0.8, 900), trailing edge spring(0.85, 260) | Two-edge stretch |
| stagger | 45 ms per item, max 8 items | List/section entrance |
| shimmer | 1400 ms linear loop | Skeletons |
| fades | 180–220 ms | Cross-fades |

- Featured carousel: horizontal pager with parallax — the artwork layer shifts by 0.38× of the page
  offset horizontally and 0.35× of the scroll offset vertically; side pages scale to 0.95.
- Card → detail: shared element for icon (`sharedElement`) and title (`sharedBounds`, scale to bounds).
- Action button: Get → ring with determinate progress → Install → Open; light haptic on each state
  change, small radial burst on success.
- **Reduce motion** (system animator scale 0, or Settings → Motion → Reduced): no parallax, no
  springs, no shared transitions, no stagger, no burst; short fades only.
- Performance: hashing, APK inspection, Palette, README parsing and JSON I/O run on
  `Dispatchers.IO/Default`; composition reads animated values in draw/layout lambdas where possible.

## Iconography

Glyphs (Discover, Updates, Installed, Settings, etc.) are drawn as vector paths in code. The app logo
(`docs/assets/logo.svg`, adaptive launcher icon) is an arched gallery window with a vermilion "V" on a
shelf, drawn by hand as SVG / vector drawable. Apps without a downloaded APK get a letter icon on a
gradient derived from the repo name — never a fake icon.
