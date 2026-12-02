# Conventions — UX

- **Theme:** Material 3, dynamic color on Android 12+ with a fallback palette; light and dark (`ShowScoutTheme`).
- **Languages:** English (`values/`) and Spanish (`values-es/`). No hardcoded user-facing text.
- **Accessibility:** `contentDescription` on meaningful images (`null` on decorative ones), 48 dp touch targets, headings marked, errors announced (live region), scalable text.
- **States:** Idle (hint "Search for a show"), Loading (skeleton rows with shimmer, no external library), Empty (icon + text), Error (text + Retry), Success.
- **List row:** small poster + name + year · genres + rating.
- **Detail:** large poster, name, genres, premiere–end, status, rating, network, language, runtime, schedule, summary, official site and IMDb links.
