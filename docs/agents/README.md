# Agent rules

The project rules for the Claude Code agents in `.claude/agents/`; each rule is written once.

| File | Covers | Read by |
|---|---|---|
| `readability.md` | Java-like Kotlin style in `src/` (ADR 10) | coder, tester, reviewer |
| `engine-rules.md` | production code: contract, game logic, visibility, scope | coder, reviewer |
| `testing-rules.md` | tests: form, seeding, helpers, what to test, timing | tester, reviewer |
| `docs-rules.md` | docs: truth to the code, language, form, report | documenter, reviewer |

The reviewer reads all four files as its checklist.
