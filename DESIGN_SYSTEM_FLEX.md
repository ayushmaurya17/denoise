# Denoise — Flexible Design System & UI Guidelines

The visual design of Denoise is **intentionally decoupled and flexible** so it can evolve as requirements change (e.g., shifting between Ultra-Minimal Monochrome, Material You Dynamic Color, or custom tactile styles) with minimal code churn.

## 1. Core Principles
- **Calm over cluttered:** Surface the 1–2 insights that matter first; tuck raw logs and deep settings behind clean tabs or sheets.
- **Progressive disclosure:** Weekly/Daily Audit stays scannable in under 15 seconds. Full details expand on tap.
- **Consistent 3-Tab Shell (adaptable):**
  1. **Audit** (Daily/Weekly report, Peak Noise heatmap, Top Noisy Channels, "Turn Off" actions)
  2. **Vault** (Searchable local history, category chips, Quick Recover)
  3. **Data / Privacy** (Protected categories, Excluded messaging apps, Opt-in JSON export, Theme toggle)

## 2. Token Architecture (Mandatory in `ui/theme/`)
Never hardcode colors, dimensions, or text styles inside screens. Route everything through:
- `Color.kt` — Semantic roles only (`bgPrimary`, `surfaceCard`, `textPrimary`, `textSecondary`, `accentNoise`, `accentProtected`, `accentSuccess`).
- `Type.kt` — Scale tokens (`displayStat`, `headlineSection`, `bodyPrimary`, `labelChip`, `monoMeta`).
- `Shape.kt` — Radius tokens (`cardRadius`, `sheetRadius`, `chipRadius`, `buttonRadius`).
- `Spacing.kt` — `CompositionLocal` spacing scale (`xs=4.dp`, `sm=8.dp`, `md=16.dp`, `lg=24.dp`, `xl=32.dp`).
- `Theme.kt` — Supports **Light Mode**, **Dark Mode**, and **System / Dynamic Material You (Android 12+)** toggle seamlessly.

## 3. Component Decoupling
- Build stateless, reusable composables (`NoiseMetricCard`, `ChannelAuditRow`, `HourlyHeatmapBar`, `CategoryFilterChip`) that accept pure data classes and lambda callbacks.
- Keep all UI states cleanly represented via immutable `UiState` data classes so screens can be redesigned freely without touching ViewModels or DAOs.
- Always support edge-to-edge layout (`enableEdgeToEdge()`) and respect `WindowInsets` on modern Android versions.
