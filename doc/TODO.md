# Project Tasks: Nangor Blast

Local tracker. IDs, completion criteria, and dependencies come from `ARCHITECTURE.md`; phases, first-PR dates, and the fallback rule come from `WORKFLOW.md`; ownership at Milestone 1 is in `TASK-DIVISION.md`.

- **Status:** `Pending`, `In progress`, `Blocked`, or `Done`. Mark `Done` only after the completion criteria were checked; write what was checked in the last column.
- **Priority:** `Must` (mandatory spec or milestone) or `Bonus`.
- **Due:** the date the task's PR must be merged into `main`. In Phase 1 it is the first-PR tripwire; a task that misses it goes to the lead.
- **Updating:** change your own rows in the same PR as the work. For `Blocked`, say what must happen first.

Last updated: 29 Nov 2026. Milestone 1 submitted; every Must task of the lead's and the enemy stream is Done; B-01 and B-05 wait only on the other streams. Merged into `main`: W-03 (PRs #8 and #9, 25 Nov), E-01 (PR #11, 26 Nov), E-02 (PR #12, 28 Nov), E-03 to E-05 (PRs #14 to #16, 29 Nov). Arthuro has no commits on `main`, and W-01 is not merged. I-01 was due 28 Nov and has no recorded result. Every PR targets `main`.

## Progress

| Stream | Owner | Must done | Bonus done |
| --- | --- | --- | --- |
| Engine & Integration | Taufiq | 8 / 8 | 0 / 2 |
| Player & Arsenal | Arthuro | 0 / 6 | 0 / 2 |
| Enemies | Arion | 5 / 5 | None |
| World & Editor | Vinandiar | 1 / 5 | 0 / 1 |
| Documents, milestones, integration | Team | 8 / 15 | None |

## Phase 0 and Milestone 1 (12 to 17 Nov)

| ID | Task | Owner | Spec | Priority | Depends on | Due | Status | Next step or verification |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| D-00 | Project documents (PRD, architecture, tracker, workflow) | Taufiq | None | Must | None | 12 Nov | Done | Written 12 Nov. |
| C-01 | Gradle scaffold, wrapper, `Makefile`, folders | Taufiq | Milestone 1 repository rules | Must | None | 14 Nov | Done | 22 Nov, GNU make 4.4.1 (`winget install ezwinports.make`) from PowerShell: `make clean`, `make build` (installs `build/install/nangor-blast`), `make test` (78 tests, 0 failures), `make run` (log shows the terminal window opening, the game loop starting, and `MENU -> PLAYING` on `1`), `make run-gui` (log shows `GUI started`). `make clean` also works from Git Bash, because make runs these simple commands without the shell. |
| C-02 | `core` contracts and runnable stub skeleton | Taufiq | F00.1 | Must | C-01 | 14 Nov | Done | 12 Nov. All `core` types compile; the skeleton starts and draws White Glacier. Fakes: `engine.stub.*` for running the game, `src/test/java/nangorblast/core/fake/FakeWorld` for stream unit tests. `core` is frozen. |
| M-01 | Schedule Asistensi 1 | Taufiq | Asistensi | Must | None | 15 Nov | Done | Held before Milestone 1. |
| M-02 | Asistensi 1; each attendee submits the form within 1 h | All | Asistensi | Must | M-01 | 16 Nov | Done | Pending: Taufiq records the assistant's answers in PRD pending decisions. |
| M-03 | Invite the assistant to the repository | Taufiq | Milestone 1 | Must | None | 17 Nov | Done | Part of the Milestone 1 submission. |
| M-04 | Class-diagram PDF | All, merged by Taufiq | Milestone 1 | Must | C-02 | 17 Nov | Done | Submitted. Pending: add the submitted PDF to `doc/`, which the spec says holds the PDFs. |
| M-05 | Task-division PDF | Taufiq | Milestone 1 | Must | None | 17 Nov | Done | Submitted. Pending: add the submitted PDF to `doc/`. |
| M-06 | Submit Milestone 1 form | Taufiq | Milestone 1 | Must | M-03, M-04, M-05 | 17 Nov | Done | Form submitted. No `milestone-1` tag was created; none is required by the spec. |

## Phase 1: MVP (22 to 28 Nov)

| ID | Task | Owner | Spec | Priority | Depends on | Due | Status | Next step or verification |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| D-01 | Align documents with spec v1.2, move to `doc/`, fold `CLAUDE.md` into other documents, re-plan to 4 Dec | Taufiq | Spec v1.2 | Must | D-00 | 22 Nov | Done | 22 Nov: no `docs/` folder references remain, the writing-style grep is clean, 67 tests pass. Merged into `main` with PR #3 on 22 Nov; every stream branches from `main`. |
| C-03 | Game loop and threads | Taufiq | F09.3 | Must | C-02 | 14 Nov | Done | 12 Nov. `GameLoopTest`: threads `input`, `game-loop`, `render`; keys handled in arrival order; snapshot every tick; game state touched only on `game-loop`; an input flood cannot stall a tick; 60 s soak test passed (`./gradlew test -Psoak=60`, 60.2 s, no deadlock or error). |
| C-04 | State machine, initialization, restart | Taufiq | F00.2, F00.4, F09.2 | Must | C-03 | 14 Nov | Done | 12 Nov. `GameInitializerTest` checks F00.2 #1 to #8 in order and that restart restores map, timer, and lives; invalid or missing maps throw and keep the menu (`GameSessionTest`). MENU, PLAYING, PAUSED, WIN, LOSE all reached in tests. |
| C-05 | Score, timer, win/lose | Taufiq | F08, F09.4 | Must | C-04 | 14 Nov | Done | 12 Nov. `RulesTest`, `GameTest`: 100 and 500 from `EnemyDefeated`; bonus 100 per life and 10 per second only on WIN and once; timer 0 or no lives gives LOSE; WIN needs all `requiredForWin` enemies gone and a player on X. |
| C-06 | CLI renderer and HUD | Taufiq | F09.3, F07.2 | Must | C-02 | 14 Nov | Done | 12 Nov. `CliRendererTest` on a virtual terminal: `DESIGN.md` glyphs, map row text, lives, score, timer, selected bomb, boss HP. Screenshots of the real window match the layout. Lanterna redraws only changed cells; flicker was checked on still screenshots only. |
| C-07 | Input mapping; menu, how-to-play, pause, end screens | Taufiq | F09.1, F09.5 | Must | C-04 | 14 Nov | Done | 12 Nov. `GameSessionTest`, `KeyBindingsTest`: F09.1.2 #1 to #6 (invalid key shows an error), How to Play lists configured keys, pause freezes the timer and entities, resume continues, restart and back-to-menu work. Keys are in `config/game.properties`. |
| P-01 | `Player`, `DefaultPlayerFactory`: movement, collision | Arthuro | F01.1, F01.2.1, F01.2.3 | Must | C-02 | 28 Nov | Pending | Replace `StubPlayer` in `Wiring`. Needs PRD pending #7 (base speed). |
| A-01 | `Bomb`, `NormalBomb`, `BombFactory`: placement, capacity | Arthuro | F02.1, F02.2.1, F02.3, F01.2.5 | Must | C-02 | 28 Nov | Pending | None |
| E-01 | `Enemy`, `NormalEnemy`, `PatrolBehavior`, `DefaultEnemyFactory` | Arion | F05.1, F05.2 | Must | C-02 | 28 Nov | Done | 25 Nov. `NormalEnemyTest`, `PatrolBehaviorTest`, `DefaultEnemyFactoryTest` on `FakeWorld`: 1 health, 100 points, dies only to explosions and scores once, blocks movers, steps at its speed (2 tiles/s until PRD pending #7), patrols back and forth on the longest straight line through its spawn and turns around when blocked. `Wiring` builds normal enemies with `DefaultEnemyFactory`; the boss stays `StubEnemy` until E-03. 29 Nov, lead review: `Enemy.onHit` ignored `activationId`, which the 28 Nov review missed; fixed with E-03. |
| W-01 | `TextMapLoader`, `TileFactory`: map file, spawn data | Vinandiar | F00.2, F07.1, F07.2, F07.3.4 | Must | C-02 | 28 Nov | Pending | Replace `StubMapLoader` in `Wiring`. `TileFactory` maps `#`, `D`, `R`, `.`, `X` to the W-03 classes, which also retires `StubTile`. |
| W-03 | `FloorTile`, `ExitTile`, `Block` and its three subclasses | Vinandiar; `ReinforcedBlock` by Taufiq | F04 | Must | C-02 | 28 Nov | Done | 25 Nov. Vinandiar merged `FloorTile`, `ExitTile`, `Block`, `IndestructibleBlock`, `DestructibleBlock` with tests (PR #8). The lead added `ReinforcedBlock` (takeover of the missing class, `fix/W-03-block-cleanup`), English comments with spec references, and tests that a destroyed block becomes inactive. Checked: F04.1, F04.2.1 #1, #2, F04.2.2 #1, #2, #4, F04.2.3 #1 to #4; a destroyed block becomes walkable floor; `./gradlew test` 107 tests, 0 failures. Left for W-05: the hidden power-up of F04.2.2 #3. The tiles reach the game when W-01 wires `TileFactory`. PR #8 was merged with a merge commit and no `(W-03)` suffix. |
| P-02 | `Player` lives, damage, invulnerability, respawn | Arthuro | F01.2.2, F01.2.4 | Must | P-01 | 28 Nov | Pending | None |
| A-04 | `Explosion`: propagation, damage, chain reaction | Arthuro | F03, F02.3 #7, #8 | Must | A-01 | 28 Nov | Pending | None |
| I-01 | Integration checkpoint 1: playable menu to WIN or LOSE with the real streams | Taufiq and all | F09 | Must | Phase 1 tasks | 28 Nov | Pending | Run `skills/integration-check/SKILL.md` (rows 1 to 9) on `main`. The lead takes over any Phase 1 task without a merged PR (fallback rule). |

## Phase 2: Full mandatory (26 to 30 Nov)

| ID | Task | Owner | Spec | Priority | Depends on | Due | Status | Next step or verification |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| C-08 | Distinct bomb sprites: one `SpriteId` per `BombType` | Taufiq | F02.3 #10 | Must | C-06 | 27 Nov | Done | 22 Nov. `SpriteId.BOMB` replaced by `BOMB_NORMAL` (`o`), `BOMB_PUMPED` (`O`), `BOMB_REMOTE` (`@`), each with its own `DESIGN.md` color token; `PaletteTest` checks three distinct glyphs and colors that no other sprite uses; `CliRendererTest` renders the three on row 2; `CLASS-DIAGRAM.md` counts 23 values. For Arthuro: each `Bomb` subclass returns its own value from `sprite()`. |
| A-02 | `PumpedBomb` and bomb selection | Arthuro | F02.2.2, F02.3.2, F02.3 #2, #4 | Must | A-01 | 27 Nov | Pending | None |
| A-03 | `RemoteBomb` and detonate | Arthuro | F02.2.3, F02.3.3 | Must | A-01 | 27 Nov | Pending | None |
| E-02 | `ChaseBehavior`, `ChaseState` | Arion | F05.2 | Must | E-01 | 27 Nov | Done | 27 Nov. `ChaseBehaviorTest`: patrols while the player is 4 or more tiles away, switches to `CHASE` at 3 tiles and follows the shortest open path (goes around walls), ignores a player with no lives, and walks back to the nearest tile of its patrol path when the player leaves. `DefaultEnemyFactoryTest`: 3 patrol and 2 chase enemies (spawn indices 2 and 4, the two farthest from the player spawn, so no chaser starts in range). Merged 28 Nov with PR #12, one day after the due date; the last commit of the branch is from 27 Nov. 28 Nov, lead review: F05.2 #1 to #5 each have a test; `./gradlew test` 128 tests, 0 failures; `enemy` imports only `core`; diagram 5 and `ARCHITECTURE.md` updated by the lead. |
| W-02 | `MapRulesValidator` | Vinandiar | F00.3 | Must | W-01 | 28 Nov | Pending | Replace `StubMapValidator`. B-03 starts after this merges. |
| W-04 | `IceTile` sliding | Vinandiar | F07.3.4, F01.2.1 | Must | W-03 | 28 Nov | Pending | PRD pending #3 has a proposed default (player only) awaiting Taufiq. |
| E-03 | `BossEnemy`, `AttackPhase`, `AttackPattern`, `Mantis` | Arion | F05.3.1 | Must | E-01 | 28 Nov | Done | 29 Nov. `BossEnemyTest` with a fake attack: idle until a player enters the arena, then a random usable attack with no immediate repeat (repeats only when it is the only usable one); 1 s warning with `!` markers on the fixed target tiles; the player is hit once per activation; 5 s cooldown, vulnerable for the first 4 s only after attacks that allow it; damage only while vulnerable (Pumped Bomb 2); phase 2 at 4 health with one `BossPhaseChanged`; 500 points on defeat. Also `Arena` (proposed for PRD pending #10: columns 6 to 13, rows 6 to 9) and `AttackMarker`; `Wiring` now builds Mantis with `DefaultEnemyFactory`. Merged 29 Nov (PR #14), one day after the due date. 29 Nov, lead review found and fixed (`fix/E-03-boss-damage`): an explosion that hits on every tick took Mantis from 8 to 0 health in 0.5 s because `Enemy.onHit` ignored `activationId`; regression test in `BossEnemyTest`; `./gradlew test` 167 tests, 0 failures. Not checked: a real bomb against Mantis (needs A-01, A-04) and play by hand. |
| W-05 | `PowerUp`, `PowerUpType`, `PowerUpDropSystem` | Vinandiar | F06 | Must | W-03 | 29 Nov | Pending | Decide PRD pending #5 by 26 Nov. |
| E-04 | `ScytheSwipe`, `JumpSlam` | Arion | F05.3.5 | Must | E-03 | 29 Nov | Done | 29 Nov. `MantisAttacksTest`: Scythe Swipe hits the 3 tiles in front (3 x 2 in phase 2), faces the player, stops at blocks, is used only when the player is in reach, and leaves Mantis vulnerable; Jump Slam targets the player's tile at warning start, hits 3 x 3 (5 x 5 in phase 2) without block tiles, lands inside the arena (next to the player if the tile is taken), is used only when the player is in the arena, and leaves Mantis vulnerable. Merged 29 Nov (PR #15). 29 Nov, lead review: the rules are met; durations, depth, and radius are now named constants. |
| E-05 | `Spiderling` (spawns `Hatchling`), `WallCrawl` | Arion | F05.3.5 | Must | E-03 | 30 Nov | Done | 29 Nov. `MantisSummonAndCrawlTest`: Spiderling summons 3 Hatchlings (4 in phase 2) on free tiles next to Mantis and waits while 4 are alive; a Hatchling has 1 health, always chases, gives 0 points (proposed for PRD pending #9), and is not needed to win (PRD pending #4 default); Wall Crawl moves along a path inside the arena to a wall tile at least 3 tiles away, deals no contact damage while moving, and is followed by a Scythe Swipe in phase 2; a 60 s phase-2 fight on White Glacier keeps Mantis inside the arena. Merged 29 Nov (PR #16). 29 Nov, lead review found and fixed (`fix/E-03-boss-damage`): Wall Crawl moved through an enemy that stepped into its path, now it stops before it (regression test in `MantisSummonAndCrawlTest`); `Spiderling` counts its own Hatchlings instead of using `instanceof`. |
| I-02 | Integration checkpoint 2: feature freeze, US-01 to US-09 pass | Taufiq and all | F00 to F09 | Must | all Must tasks | 30 Nov | Pending | Run `skills/integration-check/SKILL.md` (rows 1 to 18) on `main`. The lead takes over any Must task not Done. |

## Phase 3: Bonus (26 Nov to 2 Dec)

Every bonus is delivered in full. A bonus with no merged PR by 1 Dec goes to the lead, with Arion as backup.

| ID | Task | Owner | Spec | Priority | Depends on | Due | Status | Next step or verification |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| B-01 | JavaFX view | Taufiq | B01 | Bonus | C-02 | 1 Dec | In progress | 22 Nov: JavaFX now starts on the lead's laptop (`make run-gui` logs `GUI started`). `GuiRendererTest` draws the main menu, How to Play, game, pause, and game-over screens off-screen from real snapshots, checks a wall tile's color, and saves each frame to `build/gui-snapshots/`; `GuiLauncherTest` checks the key mapping. Fixed: the GUI message line said "P or Esc to pause" on the pause and game-over menus; both views now take the hint from `HudText.hint`. Left: integration-check row 19 with the real streams after I-01, including key presses in the window. |
| B-02 | Bomb Kick (`Bomb.kick`) | Arthuro | B02 | Bonus | A-04 | 2 Dec | Pending | Starts when A-04 merges. |
| B-03 | `MapEditor`, `MapWriter`: Map Maker with save and load | Vinandiar | B03 | Bonus | W-02 | 2 Dec | Pending | Starts when W-02 merges (28 Nov); largest bonus at 4 points. |
| B-04 | Local multiplayer (co-op) | Arthuro | B04 | Bonus | P-02 | 2 Dec | Pending | Starts when P-02 merges. `Game` already holds `List<PlayerAgent>` and `config/game.properties` has the player 2 keymap. |
| B-05 | Pattern audit and write-up | Taufiq | B05 | Bonus | I-02 | 2 Dec | In progress | 22 Nov: five patterns are in the code (MVC, State, Factory, Observer, Command); `ARCHITECTURE.md` has, for all six, the classes and the reason each one solves a problem in this game, ready for the buklet. 28 Nov: Strategy is in the code (`EnemyBehavior`, E-01 and E-02). 29 Nov: `AttackPattern` and `AttackPhase` too (E-03 to E-05). Left: `TileFactory`, `BombFactory`, and `PowerUpDropSystem` arrive with W-01, A-01, W-05; final audit (integration-check row 23) after I-02. |

## Phase 4: Release (1 to 4 Dec)

| ID | Task | Owner | Spec | Priority | Depends on | Due | Status | Next step or verification |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| M-07 | Asistensi 2; forms within 1 h | All | Asistensi | Must | I-02 | 3 Dec | Pending | Contact the assistant by 1 Dec; bring the open PRD pending decisions. |
| I-03 | Final integration test with bonuses on | All | Pedoman 11 | Must | I-02, bonuses | 3 Dec | Pending | Run `skills/integration-check/SKILL.md` (rows 1 to 23) with bonuses on. |
| M-08 | Buklet: A5, at most 15 pages, PDF in `doc/` | All; editor pending | Buklet | Must | I-02 | 3 Dec | Pending | Pending: the team picks an editor. Each member writes their stream's section. |
| M-09 | Log activity, one table per member, PDF in `doc/` | All, merged by Taufiq | Log Activity | Must | None | 3 Dec | In progress | 25 Nov: `doc/log/` has one file per member. Taufiq's and Vinandiar's files hold the work in the repository from 12 to 25 Nov, drafted by the lead from the commits and this tracker; each member confirms or rewrites their rows in their own words. Arthuro's and Arion's files hold Asistensi 1 and the class diagram. Everyone adds a row whenever they work. 28 Nov: Arion added the E-01 and E-02 rows. |
| M-10 | Release `v1.0.0`, repository public, submit form | Taufiq | Milestone 2 | Must | I-03, M-08, M-09 | 4 Dec | Pending | Publish by midday 4 Dec; deadline 20.10. |

## Blockers and Open Questions

| # | Item | Waiting on |
| --- | --- | --- |
| 1 | On 29 Nov P-01, P-02, A-01, A-04, and W-01 have no merged PR; their due date was 28 Nov, so I-01 cannot pass | Taufiq applies the fallback rule: takes each task over, or records the owner's finish time within 24 hours |
| 2 | PRD pending decisions 1 to 7 and 9 to 11 | Taufiq (Asistensi 1 answers, group number) and Asistensi 2 |
| 3 | Every member needs GNU make | Each member on Windows: `winget install ezwinports.make` (the lead's machine has it since 22 Nov) |
| 4 | Lanterna has no Windows console backend: from cmd or PowerShell the game opens Lanterna's terminal window (Linux and macOS use the real terminal) | PRD pending #11 |
| 5 | A-02 and A-03 (due 27 Nov) and W-02 and W-04 (due 28 Nov) are overdue, and W-05 is due 29 Nov; A-02 and A-03 wait for A-01, W-02 waits for W-01 | Pending: Taufiq moves these dates or applies the fallback rule before I-02 (30 Nov) |
| 6 | `docs/enemy-status-update`, `feature/enemy-E-03-boss`, `feature/enemy-E-04-scythe-jump`, and `feature/enemy-E-05-spiderling-crawl` are merged but still on `origin`, and PRs #1 to #16 were merged with merge commits, against branch rule 4 | Taufiq deletes the branches and picks "Squash and merge" |
| 7 | Enemy values that need a decision: Hatchling score 0 or 100 (PRD pending #9), the Mantis arena (PRD pending #10), and base speeds (PRD pending #7), which are constants in `enemy` because `config/game.properties` has no speed keys | Taufiq, then Asistensi 2 |
| 8 | `engine.stub.StubEnemy` is no longer wired; only `GameTest` uses it | Taufiq moves it to the test sources or deletes it |
