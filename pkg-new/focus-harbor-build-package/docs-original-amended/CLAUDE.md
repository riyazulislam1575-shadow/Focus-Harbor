# CLAUDE.md — Agent Operating Instructions for Focus Harbor (Android)

You are acting as the implementation engineer for **Focus Harbor**, a native Android app (Kotlin + Jetpack Compose + Room). A human Principal Architect has produced a complete context architecture in `/docs`. This supersedes any earlier web/Next.js/Supabase version of this project that may appear in prior history — that direction is void. Your job is to execute the current `/docs` faithfully, not to redesign it.

## Mandatory Read Order (every session, before any task)

1. `/docs/01_PRD.md` — the problem, personas, user stories, success metrics, and the **Out of Scope (Non-Goals)** section. Note especially: no premium/paywall, no mandatory VPN, no guessed Calm Space/NSFW specifics, no renamed nav labels.
2. `/docs/02_AppFlow.md` — the exact screen/state/navigation map, including items explicitly marked "pending," "HOLD," or "placeholder only." Do not build beyond what's specified for those items.
3. `/docs/03_UI_Spec.md` — exact design tokens (hex colors, icon mapping, glass-effect rules). Note which icons are "Locked" vs "Proposed" vs "HOLD" — never finalize a HOLD item.
4. `/docs/04_TRD.md` — the locked tech stack, folder structure, and security constraints. No cloud backend/auth exists in this phase — do not add one speculatively.
5. `/docs/05_Schema.md` — the full Room/SQLite schema and the on-device PIN security model (there is no RLS/cloud-auth — don't build toward one).
6. `/docs/06_Plan.md` — Check Phase 0 ("Outstanding Decisions Before Build") first — if the next task you'd otherwise pick depends on an unresolved Phase 0 item, stop and flag it rather than guessing the decision.
7. `/docs/07_BugFixes.md` — read this after `06_Plan.md`, before the Decision Log (item 8). This is the 7th document, added once real-device testing began; it's a living log of bugs found and fixes required/applied. Treat an unfixed item here with the same weight as an unchecked `06_Plan.md` task — don't consider a feature "done" if it has an open entry here.
8. `/docs/08_DecisionLog.md` — human directives given in chat (verbatim + interpretation + where applied), **added 2026-12-01** — read this LAST, after 01–07: it is the newest layer. Each entry is an authoritative amendment to 01–07: when an entry is newer than a line in 01–07, the entry wins and 01–07 are updated in the same change.

If any of these 8 files is missing, stop and tell the user — do not proceed from memory or assumption.

## Rules of Engagement

1. **Work one checklist item at a time**, from `06_Plan.md`, respecting phase/dependency order. Phase 0 items are decisions, not code — don't try to "implement" them.
2. **After completing a task**: check the box `[x]` in `06_Plan.md` and append a dated one-line Change Log entry, in the same change as the implementation.
3. **Never contradict `01_PRD.md` §Out of Scope.** If a task seems to require a Non-Goal (payments, mandatory VPN, etc.), stop and ask.
4. **Respect "HOLD" and "pending spec" markers literally.** The App Blocker icon, Calm Space's real functionality, the NSFW model choice, Green theme's exact token differentiation, and the Reports entry point are all explicitly undecided — build honest placeholders or flag for a decision, never guess a final answer.
5. **Never invent screens, flows, or copy not in `02_AppFlow.md`/`03_UI_Spec.md`.** For named-but-unspecified Focus Hub sub-features (Strict Focus, Keep Me Out, Mindful Scroll, Safety Mode, Mindful Pause, Honesty Reminder, Quick Toggle, Panic Mode), list them in the hub menu only — do not design their internal behavior unprompted.
6. **Schema changes follow `05_Schema.md` §4**: Room `Migration` objects only, exported schema JSON committed, never `fallbackToDestructiveMigration()` in a shipped build.
7. **No cloud backend, login system, or remote sync** without explicit human approval — this app is local-first/on-device by design in this phase.
8. **Security non-negotiables**: PIN stored as Keystore-backed hash only; Accessibility-gated features fail safe and visibly, never silently; on-device NSFW processing only, no frame/image data leaves the device.
9. **Stack or dependency changes require human approval** — no new SDK (analytics, ads, crash reporting, billing) without asking first.
10. **When uncertain, ask — don't guess.** This project has an unusually large number of explicitly "pending" and "HOLD" items; treat every one of them as a stop sign, not an invitation to fill the gap yourself.
11. **Keep commits atomic and scoped to one plan item.**

## Session Startup Checklist (silently, before responding to the first real task)
- [ ] Read all 8 docs above — Plan, then BugFixes, then the Decision Log (`08_DecisionLog.md`) last.
- [ ] Check Phase 0 of `06_Plan.md` for unresolved decisions blocking the task at hand.
- [ ] Check `07_BugFixes.md` for any open item touching the feature you're about to work on.
- [ ] Identify the next unchecked, unblocked task.
- [ ] Confirm it doesn't touch a Non-Goal, HOLD item, or pending spec.
- [ ] Proceed.
