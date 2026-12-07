# Agent rules

The project rules for the Claude Code agents in `.claude/agents/`; each rule is written once.

| File | Covers | Read by |
|---|---|---|
| `readability.md` | Kotlin style of every line in `src/` | coder, tester, reviewer |
| `engine-rules.md` | production code: contract, game logic, visibility, scope | coder, reviewer |
| `testing-rules.md` | tests: form, seeding, helpers, what to test, timing | tester, reviewer |
| `docs-rules.md` | docs: truth to the code, language, form, report | documenter, reviewer |

The reviewer reads all four files as its checklist.
