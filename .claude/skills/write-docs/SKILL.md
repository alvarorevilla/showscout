---
name: write-docs
description: Use when writing or changing any ShowScout documentation (docs/, specs/, CLAUDE.md, README, skills).
---

# Write docs
- English in the repo; Spanish only when talking to the owner.
- One topic per file, short. Sections: Summary · How it works · Why · Rules · Pitfalls · Related.
- Explain **why** and the **rejected alternative**; never only "what".
- Every decision gets a row in `docs/architecture/decisions.md` (choice · why · rejected alternative).
- Change docs in the same PR as the code they describe.
- No references to other companies, their apps or internal material.
- Before committing: relative links resolve, code fences are balanced, no leftovers of old names.
