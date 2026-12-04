# Log Activity: Taufiq Muhammad Arif

Taufiq Muhammad Arif / 18225018

| Waktu | Kegiatan | Hasil |
| --- | --- | --- |
| 12 November 2026 | Wrote the PRD, architecture plan, task tracker, and workflow (D-00) | Documents merged into `main` with PR #1 |
| 12 November 2026 | Built the `core` contracts and the runnable stub skeleton (C-02) | Every `core` type compiles; the skeleton starts and draws White Glacier |
| 12 November 2026 | Built the game loop with the `input`, `game-loop`, and `render` threads (C-03) | `GameLoopTest` passes; a 60 s soak test ran without deadlock or error |
| 12 November 2026 | Built the state machine, initialization, and restart (C-04) | `GameInitializerTest` and `GameSessionTest` pass; all five game states are reached |
| 12 November 2026 | Built score, timer, and win and lose rules (C-05) | `RulesTest` and `GameTest` pass |
| 12 November 2026 | Built the CLI renderer, HUD, input mapping, and menu screens (C-06, C-07) | `CliRendererTest` and `KeyBindingsTest` pass; screenshots match the layout |
| 15 November 2026 | Scheduled Asistensi 1 (M-01) | Asistensi held before Milestone 1 |
| 16 November 2026 | Attended Asistensi 1 (M-02) | Form submitted |
| 17 November 2026 | Rewrote the class diagram to match the code and the spec (M-04) | Class-diagram PDF submitted |
| 17 November 2026 | Wrote the task-division PDF, invited the assistant, and submitted Milestone 1 (M-03, M-05, M-06) | Milestone 1 submitted |
| 22 November 2026 | Checked the Gradle and `Makefile` targets with GNU make (C-01) | `make clean`, `make build`, `make test` (78 tests, 0 failures), `make run`, and `make run-gui` work |
| 22 November 2026 | Aligned the documents with spec v1.2 and moved them to `doc/` (D-01) | Merged with PR #3 |
| 22 November 2026 | Gave each bomb type its own sprite (C-08) | `PaletteTest` and `CliRendererTest` check three distinct glyphs and colors |
| 22 November 2026 | Added off-screen GUI tests and fixed the pause and game-over key hint (B-01) | `GuiRendererTest` draws every screen; B-01 waits for the real streams |
| 22 November 2026 | Wrote the integration-check script and the design-pattern write-up (I-01, B-05) | Merged with PRs #4 and #5 |
| 22 November 2026 | Removed the `develop` branch so every PR targets `main` | Merged with PR #7 |
| 25 November 2026 | Reviewed Vinandiar's W-03 PR against F04 and the workflow | PR #8 merged; `ReinforcedBlock`, the task ID, the tracker row, and the log were missing |
| 25 November 2026 | Took over the rest of W-03: added `ReinforcedBlock`, English comments with spec references, and more block tests | W-03 Done; 107 tests, 0 failures |
| 25 November 2026 | Moved every Phase 1 due date and I-01 to 28 Nov, and created the log activity files | `WORKFLOW.md`, `TODO.md`, and `doc/log/` updated |
| 28 November 2026 | Reviewed Arion's E-01 and E-02 PRs against F05.1, F05.2, and the workflow | Code and tests meet the spec (128 tests, 0 failures); updated class diagram 5, `ARCHITECTURE.md`, README, and `TODO.md` |
| 29 November 2026 | Reviewed Arion's E-03 to E-05 PRs against F05.3.1, F05.3.5, and the workflow, and fixed the defects found | One explosion killed Mantis (the cause was already in E-01 and missed on 28 November) and Wall Crawl passed through enemies; both fixed with regression tests, 167 tests, 0 failures |
| 1 December 2026 | Took over the open tasks of Player & Arsenal under the fallback rule: player, bombs, explosion, Bomb Kick, and co-op (P-01, P-02, A-01 to A-04, B-02, B-04) | Code and tests complete; waits for merge and the manual integration check |
| 1 December 2026 | Took over the open tasks of World & Editor: map loader, validator, Ice Tile, power-ups, and Map Maker (W-01, W-02, W-04, W-05, B-03) | Code and tests complete; decision on PRD #5 recorded |
| 1 December 2026 | Wired the real streams, removed the placeholders, and ran the integration tests (I-01, I-02, B-01, B-05) | 306 tests, 0 failures; a bot plays White Glacier to the win screen |
| 1 December 2026 | Redesigned the JavaFX view: drawn tiles and characters, smooth movement, hearts and bars in the HUD (B-01) | 320 tests, 0 failures; the manual check in the window is open |
| 1 December 2026 | Changed the JavaFX view to 2.5D: raised blocks, depth order, shadows, reflections, and Mantis's leap (B-01) | 330 tests, 0 failures; the manual check in the window is open |
| 3 December 2026 | Added the difficulty modes Creative, Easy, Medium, and Hard as the BXX creativity bonus (BX-01) | 359 tests, 0 failures; Hard stays the default and the game of the spec |
| 4 December 2026 | Ran the manual integration check (rows 1 to 24) with every bonus on | Every row passes; all tasks in `TODO.md` marked Done |
| 4 December 2026 | Added the buklet and the combined log activity to `doc/` and prepared the `v1.0.0` release (M-08, M-09, M-10) | `doc/K2_F_Buklet.pdf` (A5, 14 pages) and `doc/K2_F_Log_Activity.pdf` |
