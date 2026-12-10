Task 2.6 verification status update

Patch: task2-6-verification-complete-010f15d.txt
Base: 010f15d572fea27c0a05eea1d9c310bc34d97b6f
The Builder's described working tree is at this base with the Protection-resume code patch already applied. The patch changes only `focus-harbor-build-package/docs/06_Plan.md`; it does not touch or reverse the Protection-resume patch.

This docs-only update:
- Marks Task 2.6 Focus Profiles verification complete based on the human's confirmation of device checks for the list header, new-profile sheet, and existing-profile edit sheet.
- Records that GitHub Actions run #43 passed `assembleDebug` and `testDebugUnitTest` on e425b0b.
- Corrects the stale Task 2.7a note: the integrated implementation is on main at e425b0b and run #43 passed; full device verification of Focus Profile / Reels & Shorts / Study Early Exit bypass flows remains open.

Verification: the patch applied and reverse-checked against a clean 010f15d Plan file; `git diff --check` passed in the patch source worktree. No commit, push, or merge was made.
