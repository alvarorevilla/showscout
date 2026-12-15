# Class — Design system component

`:core:designsystem` · pkg `core.designsystem.component` · prefix `Scout`

## Purpose
A thin wrapper around a Material 3 component that fixes the app's look and behavior in one place. Features build their UI only with these components.

## Why it is designed this way
- **One place for look and behavior.** Shape, colors, minimum touch target, semantics and test tags are decided once; changing them later touches one file.
- **`Scout` prefix.** Own components are distinguishable from Material at a glance and imports are unambiguous (Now in Android does the same with `Nia*`).
- **Features never import `material3`.** Otherwise styling drifts screen by screen. The architecture tests enforce it ([test-architecture](../tests/test-architecture.md)).
- **Wrap only what the app uses.** No speculative components. *Rejected:* wrapping all of Material up front.

## Rules
- Name: `Scout` + the Material name (`ScoutButton`, `ScoutTopAppBar`, `ScoutSearchField`).
- Stateless: takes values and callbacks, plus `modifier: Modifier = Modifier` as the first optional parameter.
- Accessibility built in: 48 dp touch targets (Material provides them: asserted on the touch bounds, not the
  drawn size), content descriptions, roles.
- One preview per relevant variant, light and dark.
- No string literals: named constants (user text in `strings.xml`).

## Template
```kotlin
/** Sample label for the preview only; screens pass text from `strings.xml`. */
private const val PREVIEW_TEXT = "Retry"

/**
 * Primary action button of the app (Retry, Back). Wraps Material 3 [Button] so every screen shares
 * the same shape and colors. Features use this instead of [Button]. The 48 dp accessibility
 * target comes from Material itself (40 dp drawn, touch area extended to 48 dp) and is asserted
 * by `ScoutButtonTest`; forcing a 48 dp height would only make the button taller than the spec.
 */
@Composable
public fun ScoutButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier,
        // The bright amber with dark text in both themes; light `primary` is a darker amber for
        // text.
        colors = ButtonDefaults.buttonColors(
            containerColor = ScoutTheme.colors.primaryContainer,
            contentColor = ScoutTheme.colors.onPrimaryContainer
        )
    ) {
        ScoutText(text = text, style = ScoutTheme.typography.labelLarge)
    }
}

@PreviewLightDark
@Composable
private fun ScoutButtonPreview() = ScoutTheme {
    ScoutButton(text = PREVIEW_TEXT, onClick = {})
}
```

## How to test it
Robolectric Compose tests for behavior and accessibility (click, touch target ≥ 48 dp on the touch
bounds, content descriptions, headings) and a Roborazzi screenshot per variant in light and dark
([test-screenshot](../tests/test-screenshot.md)).

## Common mistakes it prevents
- A screen using `Button` with different padding or shape than the rest of the app.
- Touch targets below 48 dp.
- Duplicated styling code across features.
