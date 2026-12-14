---
name: new-code
description: Use before writing any ShowScout class, test or module. Every piece of code starts from its template.
---

# Write new code from its template
1. Find the kind in `docs/templates/README.md`:
   - base classes → `docs/templates/archetype/`
   - feature classes (DTO, mapper, repository, use case, state, ViewModel, screen…) → `docs/templates/classes/`
   - tests → `docs/templates/tests/` · modules → `docs/templates/modules/`
2. **No template for this kind? Stop and use `new-template`.**
3. Read the layer doc: `docs/layers/{domain,data,presentation}.md`.
4. Copy the template; change names and logic only, keep its shape.
5. Always:
   - KDoc says *why*, not what.
   - Implementations `internal`; one public type per file.
   - No string literals, tests included: named constants; user text in `strings.xml`.
   - Tests named `GIVEN … WHEN … THEN …`, with `// Given // When // Then`.
   - No `runCatching` in suspend code; rethrow `CancellationException`; errors as `Outcome` (only exception: preference failures, logged; decision "Preference errors").
   - No `!!` anywhere.
   - A UI component used in two places moves to `:core:designsystem` as `Scout*`.
6. If the code needs to differ from the template, ask the owner (`ask-decision`) and update the template in the same PR.
