---
name: new-template
description: Use when ShowScout code needs a class, test or module kind that has no template in docs/templates.
---

# Missing template
No template means the shape is not decided. Stop coding.

1. Tell the owner the template is missing and confirm before creating an issue for it (`task-workflow`), e.g. `docs: template for <kind>`.
2. Research how Google (official guide, Now in Android) writes this kind.
3. Ask the owner each design point with `ask-decision`: responsibility, layer and module, naming, base class, how it is tested.
4. Write `docs/templates/<group>/<kind>.md` like the others: Purpose, Why it is designed this way, Rules, Template (with KDoc), How to test it, Common mistakes it prevents.
5. Show the draft to the owner and adjust until approved.
6. Add it to `docs/templates/README.md`; open its PR.
7. Resume the original task by copying the new template.
