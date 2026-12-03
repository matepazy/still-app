# v1.6.0

Changes since v1.5.5, including the v1.6.0 beta releases.

## New features

- Create custom themes with a guided flow for colors, an optional app icon, and a name, then save and apply them directly.
- Choose an accent and background to generate a palette, or fine-tune all six accent, background, surface, and text colors. Custom themes use one fixed palette regardless of the system's light or dark mode.
- Edit saved themes in place, with a live preview, contrast warnings, and color-picker drawers combining hue, saturation, brightness, and precise HEX input.
- Share themes directly between phones using QR codes, and preview scanned themes before importing them. No upload or account is needed.
- Let Still's launcher icon follow a custom theme, using the closest available accent and background colors.
- Use custom themes in both screen-time and Dayline widgets when their appearance follows the app.
- Add a Dayline to the single-day Statistics view, showing how screen use is distributed through the day.
- Add clearer Statistics visualizations for first-to-last use, the typical use window, quick checks versus other check-ins, weekday versus weekend use, and screen-time distribution by app category.
- Add a Reduce motion setting to stop animated navigation icons and falling leaves.
- Add Manage beta for browsing available beta releases and the latest compatible stable release, reviewing release notes, and switching versions. Beta downloads include a warning and a backup reminder.
- Add hidden version-specific artwork, opened by tapping the Still logo/version area in Settings three times.

## Tweaks

- Redesign Statistics with clearer sections for screen time, daily rhythm, weekly patterns, categories, and apps, while retaining the detailed metrics.
- Simplify comparisons with the previous day or period into a compact difference display.
- Improve trend charts, hourly charts, and heatmaps with clearer scales, labels, average markers, and selected-value details.
- Add contextual Statistics explanations for missing days, detailed-activity coverage, quick checks, and typical use windows, plus clearer empty and error states with a retry action.
- Add animated feedback to bottom-navigation buttons and animate expansion of the theme creator's detailed color controls.
- Organize custom themes into preview cards with edit, share, and remove actions. Confirm removal before deleting a theme, and confirm discarding unsaved edits.
- Combine history import and export under a Manage data drawer in Settings.
- Enable automatic app update checks by default, while preserving an existing preference. Remove the initial update-check prompt and the manual Refresh usage data setting.
- Improve spacing, alignment, and layouts across Statistics, Timeline, Compare, date controls, Settings, and widget previews, including support for larger text and narrow screens.
- Add the Theme Compose 1 package format and theme-authoring documentation.

## Fixes

- Correct typical use-window calculations around midnight by using complete days, a quiet-hours boundary, and median first and last use times. Exclude incomplete windows without changing totals for the selected range.
- Correct Statistics activity endpoints that reach midnight so they remain at the end of the day instead of wrapping to its start.
- Reduce lag when switching tabs by retaining navigation animation state and loading and caching app icons away from the UI thread.
- Rework falling-leaf animation to draw with frame updates while Today is active, addressing freezes and unnecessary recomposition.
- Preserve custom-theme colors and readable contrast on subpages, top bars, drawers, and other shared surfaces.
- Preserve saved color values when editing a theme, and keep color-picker controls synchronized with HEX input while allowing incomplete values during typing.
- Refresh widgets after custom-theme changes and apply the active palette consistently in widget previews and rendering.
- Prevent chart labels, Dayline markers, values, and widget-preview text from overlapping or clipping as text size increases. Hide the Now marker on historical Daylines.
- Filter version-switch options to avoid offering older releases that Android cannot install over an installed stable release.
- Keep imported theme data access denied by default and restrict theme evaluation to supported capabilities. Store theme packages and settings privately with atomic saves.
- Choose status-bar icon contrast appropriately for the version-artwork screen and restore the normal appearance when leaving it.
