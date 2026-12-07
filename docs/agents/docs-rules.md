# Documentation rules

Rules for `README.md`, `docs/adr/`, `GLOSSARY.md`, `CLAUDE.md` and `docs/agents/`.

## Truth to the code

- Read the code before writing.
- Every number, class, function, file and package name written must match the code exactly;
  check each one with `grep` before finishing.
- After every change recount the tests (`grep -r '@Test' src/test/kotlin | wc -l`) and
  re-check every path in `README.md` and `CLAUDE.md`.
- Change only what the code change made untrue or what was asked; remove text about code that
  no longer exists.
- New ADRs follow the format described in `docs/adr/README.md` and are added to its index.

## Language and form

- English everywhere except `README.md`, which stays Polish.
- Lines have at most 100 characters, counted in characters, not bytes: Polish letters take two
  bytes each.
- Relative paths only, no personal data.

## Report

- List the changed files, one line per file on what changed.
- Report code that contradicts an ADR; the documenter may not fix code.
- `AI_USAGE.md` is the owner's own text and `.claude/agents/*.md` is edited only by the owner:
  list every mismatch with the code in either of them in the documenter's report for the owner.
