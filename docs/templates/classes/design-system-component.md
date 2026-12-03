# Class — Design system component

`:core:designsystem` · pkg `core.designsystem.component` · prefix `Scout`

## Purpose
A thin wrapper around a Material 3 component that fixes the app's look and behaviour in one place. Features build their UI only with these components.

## Why it is designed this way
- **One place for look and behaviour.** Shape, colors, minimum touch target, semantics and test tags are decided once; changing them later touches one file.
- **`Scout` prefix.** Own components are distinguishable from Material at a glance and imports are unambiguous (Now in Android does the same with `Nia*`).
- **Features never import `material3`.** Otherwise styling drifts screen by screen. The architecture tests enforce it ([test-architecture](../tests/test-architecture.md)).
- **Wrap only what the app uses.** No speculative components. Rejected: wrapping all of Material up front.

## Rules
- Name: `Scout` + the Material name (`ScoutButton`, `ScoutTopAppBar`, `ScoutSearchField`).
- Stateless: takes values and callbacks, plus `modifier: Modifier = Modifier` as the first optional parameter.
- Accessibility built in: 48 dp minimum touch target, content descriptions, roles.
- One preview per relevant variant, light and dark.
- No string literals: named constants (user text in `strings.xml`).

## Template
```kotlin
/**
 * Primary action button of the app.
 *
 * Wraps Material 3 [Button] so every screen shares the same shape, colors and minimum touch
 * target. Features must use this instead of [Button] directly.
 */
@Composable
fun ScoutButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        modifier = modifier.defaultMinSize(minHeight = MinTouchTarget),
    ) {
        Text(text = text, style = MaterialTheme.typography.labelLarge)
    }
}

/** Accessibility minimum for interactive elements. */
private val MinTouchTarget = 48.dp

@PreviewLightDark
@Composable
private fun ScoutButtonPreview() = ScoutTheme { ScoutButton(text = PREVIEW_TEXT, onClick = {}) }

/** Sample label for the preview only; screens pass text from `strings.xml`. */
private const val PREVIEW_TEXT = "Retry"
```

## How to test it
Visual check through previews in light and dark. Behaviour (click, enabled) is covered by the screen tests and the E2E test that use it.

## Common mistakes it prevents
- A screen using `Button` with different padding or shape than the rest of the app.
- Touch targets below 48 dp.
- Duplicated styling code across features.
