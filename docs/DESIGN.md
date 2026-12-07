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

Rewritten in v0.3.0: five palettes, each with a dark and a matching light variant, chosen in
Settings → Appearance → Palette (under Theme, applied instantly, stored in DataStore as `palette`).
The default is **Night ink**. v0.2.0's "Ember night" lives on as **Cocoa** (surfaces lifted slightly for clearer cards).

Rules, all enforced for the ten variants by `ContrastTest` (unit tests, run on every CI build):

- ink, ink2, ink3, brand, positive, danger on canvas / surface / surfaceAlt ≥ 4.5:1 (WCAG AA).
- onBrand on brand and onFresh on fresh ("New" badge) ≥ 4.5:1.
- Switch: on = brand fill with onBrand thumb, off = surface track with an ink3 outline and thumb; every
  state ≥ 3:1 against the card (WCAG 1.4.11).
- Cards separate from the canvas: in dark, luminance alone is small (1.1–1.3:1), so every card also
  gets a 1 dp `cardStroke` (hairline colour, ≥ 1.3:1 to canvas; 1.25 dp in OLED).
- Accents are pushed by a per-palette `accentSaturation` (OLED 1.25×, Graphite 1.12×, Ink 1.08×) and
  keep their radial glow (`accentGlow`). The hero card keeps the app accent as its fill.

### Kakao / Cocoa

| Token | Dark | Light |
|---|---|---|
| canvas | `#1C1210` | `#F5F0E6` |
| surface | `#2C1E19` | `#FFFCF6` |
| surfaceAlt | `#3A2822` | `#EBE4D7` |
| hairline / cardStroke | `#5A3F37` | `#DCD3C3` |
| ink | `#FFF3EA` | `#17140F` |
| ink2 | `#EBD5C7` | `#4A443B` |
| ink3 | `#BC9F90` | `#675F53` |
| brand | `#FF6B47` | `#B53A1F` |
| onBrand | `#120C0A` | `#FFFFFF` |
| fresh ("New") | `#FF6B47` | `#B53A1F` |
| positive | `#8FD3A0` | `#2F6B40` |
| danger | `#FFB4AB` | `#B3261E` |

Lowest text pair: dark 4.94:1, light 4.63:1. onBrand on brand: dark 6.88, light 5.85. Switch on track vs card: dark 5.70, light 5.71; off outline vs card: dark 6.50, light 6.14.

### Gece mürekkebi / Night ink (default)

| Token | Dark | Light |
|---|---|---|
| canvas | `#110E1F` | `#F3F1F9` |
| surface | `#211C3A` | `#FFFFFF` |
| surfaceAlt | `#2E2850` | `#E6E2F2` |
| hairline / cardStroke | `#4D4478` | `#D2CCE4` |
| ink | `#F6F2FF` | `#14111F` |
| ink2 | `#D9D1F0` | `#413B57` |
| ink3 | `#A99FCB` | `#5F5878` |
| brand | `#FF7A55` | `#A8391A` |
| onBrand | `#160B07` | `#FFFFFF` |
| fresh ("New") | `#FF7A55` | `#A8391A` |
| positive | `#8FDDB0` | `#2F6B40` |
| danger | `#FFB4AB` | `#B3261E` |

Lowest text pair: dark 5.32:1, light 5.01:1. onBrand on brand: dark 7.53, light 6.43. Switch on track vs card: dark 6.32, light 6.43; off outline vs card: dark 6.59, light 6.66.

### OLED siyah / OLED black

| Token | Dark | Light |
|---|---|---|
| canvas | `#000000` | `#FFFFFF` |
| surface | `#101010` | `#FFFFFF` |
| surfaceAlt | `#1C1C1C` | `#F2F2F2` |
| hairline / cardStroke | `#4A4A4A` | `#BDBDBD` |
| ink | `#FFFFFF` | `#000000` |
| ink2 | `#E6E6E6` | `#2E2E2E` |
| ink3 | `#ABABAB` | `#595959` |
| brand | `#FF4F2B` | `#C42A0A` |
| onBrand | `#000000` | `#FFFFFF` |
| fresh ("New") | `#FF4F2B` | `#C42A0A` |
| positive | `#5CF09A` | `#1E6B36` |
| danger | `#FF8A80` | `#B3261E` |

Lowest text pair: dark 5.20:1, light 5.09:1. onBrand on brand: dark 6.41, light 5.70. Switch on track vs card: dark 5.80, light 5.70; off outline vs card: dark 8.29, light 7.00.

### Koyu orman / Deep forest

| Token | Dark | Light |
|---|---|---|
| canvas | `#0C1912` | `#EFF4EE` |
| surface | `#17301F` | `#FAFDF9` |
| surfaceAlt | `#213E2D` | `#E0E9DE` |
| hairline / cardStroke | `#3A6049` | `#C7D5C5` |
| ink | `#F0F8F1` | `#0E1A12` |
| ink2 | `#CFE3D4` | `#33463A` |
| ink3 | `#9DBBA6` | `#53685A` |
| brand | `#F4BC3A` | `#7F5500` |
| onBrand | `#191204` | `#FFFFFF` |
| fresh ("New") | `#F4BC3A` | `#7F5500` |
| positive | `#8FDDA6` | `#2F6B40` |
| danger | `#FFB4AB` | `#B3261E` |

Lowest text pair: dark 5.63:1, light 4.83:1. onBrand on brand: dark 10.71, light 6.56. Switch on track vs card: dark 8.18, light 6.40; off outline vs card: dark 6.82, light 5.86.

### Grafit / Graphite

| Token | Dark | Light |
|---|---|---|
| canvas | `#15171B` | `#F1F3F6` |
| surface | `#23272E` | `#FFFFFF` |
| surfaceAlt | `#30353E` | `#E3E7ED` |
| hairline / cardStroke | `#4C5360` | `#CBD2DC` |
| ink | `#F5F7FA` | `#101317` |
| ink2 | `#D3D8E0` | `#383F49` |
| ink3 | `#A9B1BD` | `#58616D` |
| brand | `#5AA8FF` | `#1A5DD6` |
| onBrand | `#06101F` | `#FFFFFF` |
| fresh ("New") | `#D8F24C` | `#D8F24C` |
| positive | `#D8F24C` | `#2F6B40` |
| danger | `#FFB4AB` | `#B3261E` |

Lowest text pair: dark 4.98:1, light 4.73:1. onBrand on brand: dark 7.70, light 5.86. Switch on track vs card: dark 6.05, light 5.86; off outline vs card: dark 6.93, light 6.28.

The window background (`values/colors.xml`, `values-night/colors.xml`) uses the Night ink canvas so the
splash matches the default palette; other palettes switch as soon as the first frame is drawn.

**Status bar.** Content stays edge-to-edge; every scrolling screen (Today, Updates, Installed,
Settings, Profile, onboarding) has a soft canvas-coloured gradient veil under the status bar
(`StatusBarScrim`), Detail has a short tail under its collapsing bar.

**Upper case.** `Upper.apply` uses Turkish casing (i → İ) only for Turkish UI strings; brand names
(Xiaomi, Redmi, POCO, MIUI, HyperOS, GitHub, Vitrin, Android, README, APK, OLED) are always upper-cased
with Latin rules: XIAOMI, MIUI, HYPEROS.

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
