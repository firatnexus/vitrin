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

Updated in v0.2.0. Dark is now **"Ember night"**: a warm canvas with a slight red tint instead of
cold grey or dull brown, surfaces tinted towards the app's accent, more saturated brand and accents,
and brighter ink. Every text/background pair below is ≥ 4.5:1 (WCAG AA for normal text); this is
enforced by `ContrastTest` in the unit tests. Light ink3 and the light brand were below AA in v0.1.0
(3.6:1) and were darkened.

| Token | Light | Dark | Use |
|---|---|---|---|
| canvas | `#F5F0E6` | `#1C1210` | Screen background |
| surface | `#FFFCF6` | `#271A16` | Tiles, sheets, dialogs |
| surfaceAlt | `#EBE4D7` | `#35231E` | Skeletons, segmented track, chips |
| hairline | `#DCD3C3` | `#523831` | Dividers, outlines (non-text) |
| ink | `#17140F` | `#FFF3EA` | Primary text |
| ink2 | `#4A443B` | `#EBD5C7` | Body text |
| ink3 | `#675F53` (was `#857D70`) | `#BC9F90` | Meta, captions |
| brand (vermilion) | `#B53A1F` (was `#E0482B`) | `#FF6B47` (was `#F0603F`) | Brand, "New" tag, links |
| onBrand | `#FFFFFF` | `#120C0A` | Text on brand fills |
| accent | from icon | from icon | Featured card, detail header, action button |
| accentTint / accentGlow | 6 % / 10 % | 14 % / 28 % | Accent wash on tiles and radial glow behind icons |

Measured contrast (ink / ink2 / ink3 / brand):

| Background | Light | Dark |
|---|---|---|
| canvas | 16.2 / 8.5 / 5.5 / 5.2 | 16.9 / 13.0 / 7.4 / 6.5 |
| surface | 17.9 / 9.4 / 6.1 / 5.7 | 15.5 / 11.9 / 6.8 / 6.0 |
| surfaceAlt | 14.5 / 7.6 / 5.0 / 4.6 | 13.7 / 10.6 / 6.0 / 5.3 |

**Text on accent fills.** Accents come from arbitrary icons, so the label colour is chosen
(`#120C0A` or white, whichever contrasts more) and the fill is then nudged lighter/darker until the
label reaches 4.5:1 (`Contrast.fillPair`). Accent-coloured text (links, "Update" tag) is shifted the
same way against its background (`readableOn`). The generated letter-icon hues were made more saturated.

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

### Real app icons (v0.2.0)

Tried in order, cached on disk (`files/icons`, 192 px PNG) with a stamp so they are only redone when
the source changes:

1. **Installed app** — `PackageManager.getApplicationIcon` (needs `QUERY_ALL_PACKAGES`, already
   declared). The package is matched by package name, not by app name.
2. **Repository file** — git tree lookup for `res/mipmap-*/ic_launcher*.png` (highest density first),
   `docs/icon.png`, `icon.png`, `logo.png`, `assets/icon.png`, `.github/assets/icon.png` and similar.
   Only raster files (PNG/WebP/JPEG); SVG is skipped.
3. **Release APK, partial download** — HTTP `Range` requests against GitHub's release CDN: the zip
   end record and central directory, then only `AndroidManifest.xml`, `resources.arsc` and the icon
   entries. The manifest and resource table are parsed in-app (binary XML + ARSC), the icon reference
   is resolved, and a small APK containing just those entries is rebuilt locally and handed to
   `PackageManager.getPackageArchiveInfo` so Android itself inflates the drawable. Typical cost:
   2–13 % of the APK.
4. Otherwise the letter icon stays.

**Adaptive (XML) icons.** The foreground/background layers are drawn **unmasked** with the 18 dp
safe-zone inset (the drawable is rendered into a 1.5× box so the visible 72/108 area fills the
bitmap) and flagged `fullBleed`; Vitrin then clips them to its own squircle. Monochrome layers are
ignored. Legacy bitmaps are drawn as they are (their own shape kept). If a drawable cannot be
inflated, nothing is invented — the letter icon remains.


## Performance notes (v0.2.0)

- Release build: `isDebuggable = false`, R8 minify + resource shrinking, `androidx.profileinstaller`
  with a hand-written `app/src/main/baseline-prof.txt` (no Macrobenchmark device was available to
  generate one), signed with the same fixed key as earlier builds.
- Lazy lists use stable keys; parallax, collapse and scale effects run in `graphicsLayer` (draw
  phase only); the segmented control slides with the lambda `offset {}` overload.
- Icons use one memory-cache key per icon regardless of size, so the list and the detail header share
  the decoded bitmap. In v0.1.0 the 120 dp header requested a new decode during the shared-element
  transition, which is the likely source of the hitch on open.
- Screenshots are stored downscaled (≤ 1600 px WebP) and decoded at thumbnail size in the gallery.
- None of this has been measured on a device yet; no frame-time numbers are claimed.
