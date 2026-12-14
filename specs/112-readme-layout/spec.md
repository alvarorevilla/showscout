# Spec — ISSUE-112 README layout

| | |
|---|---|
| Issue | [#112](https://github.com/alvarorevilla/showscout/issues/112) |
| Milestone | v1.0.0 |
| Status | Approved |

## Summary
The short README (#107) reads oddly: the screenshots sit inside a text paragraph and lists are heavy with bold. A cleaner layout: a centred header with the demo GIF and two screenshots in one row at the same height, short sentences without bold in the lists, one command per line in the run block.

## Spec
| # | Requirement |
|---|---|
| R1 | Centred header: title, pitch, the GIF and two screenshots in one row, all the same height, and a link to every screen |
| R2 | API endpoints in a small table; each run command on its own line with a comment, no horizontal scroll |
| R3 | Decisions as short sentences, one idea per bullet, no bold; content unchanged and every figure still true |

## Acceptance
| # | Scenario | Test |
|---|---|---|
| A1 | Every link and image in the README resolves, and it links the screenshots page | `DocsLinksTest` |
