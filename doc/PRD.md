# PRD: Nangor Blast

> **Status** Draft v2 · **Author** Taufiq Muhammad Arif (lead) · **Last updated** 1 December 2026
> **Source** `doc/IF2010_Spesifikasi_Tugas_Besar.md` (spec v1.2, revisions of 14 and 15 November 2026). Where this PRD and the spec disagree, the spec wins.

## 1. Problem Statement

IF2010 (Object-Oriented Programming) requires each group to build Nangor Blast, a real-time Bomberman game in Java that runs in a terminal. The game is how the group demonstrates seven OOP concepts, at least two design patterns, and at least three SOLID principles. Every member must be able to explain the code during asistensi and the demo; if a member cannot explain code written with generative AI, the whole group is sanctioned (spec Pedoman 8).

Four people build the game in about three weeks against two fixed deadlines. Milestone 1 was submitted. On 22 November the lead's stream is built and the other three streams have no commits, so 12 days remain for players, bombs, enemies, the map rules, and all five bonuses. This PRD fixes what is built, for whom, and what counts as done.

## 2. Goals

| Goal | Measure |
| --- | --- |
| Deliver every mandatory feature F00 to F09 for map Type D (White Glacier) | Every acceptance criterion in section 4 passes in an integrated build by 30 Nov 2026 (feature freeze, I-02). |
| Demonstrate the required concepts | Inheritance, abstract class or interface, polymorphism, generics, exceptions, collections, and concurrency each map to named classes in `ARCHITECTURE.md` and `CLASS-DIAGRAM.md`; at least 2 design patterns and at least 3 SOLID principles likewise. |
| Deliver all bonuses B01 to B05 in full | Each bonus passes its acceptance criteria by 2 Dec 2026. A bonus never breaks a mandatory feature. |
| Meet both milestones | Milestone 1 submitted (done). Milestone 2 release published by 4 Dec 2026 20.10 WIB. |
| Stay playable | The game holds its configured tick rate with no deadlock, no stuck chain explosion, and no crash on invalid input. |

## 3. Target Users

- **Player:** one person at a keyboard controlling Deeper (two people in the co-op bonus).
- **Assessors:** the course assistants, who read the code, the class diagram, and the buklet, and watch the demo.
- **Builders:** the group. Pending: Taufiq records the group number.

| NIM | Name | Role |
| --- | --- | --- |
| 18225018 | Taufiq Muhammad Arif | Lead, integrator, Engine & Integration stream |
| 18225036 | Arthuro Araf | Player & Arsenal stream |
| 18225030 | Arion Togi Mindo Napitupulu | Enemies stream |
| 18225098 | Vinandiar Firdausiyah | World & Editor stream |

AI coding agents follow `WORKFLOW.md`.

## 4. User Stories

Each story lists testable acceptance criteria (AC) and its spec section.

**US-01 Start a game (F00, F09.1)**
As a player, I want a main menu so that I can start, read the rules, or quit.
- AC: The menu shows Start Game, How to Play, and Exit when the program starts.
- AC: An invalid menu input shows an error and asks again.
- AC: Start Game loads the White Glacier map, places 1 player, 5 Normal Enemies, and Mantis, sets score 0 and timer 300 s, then enters `PLAYING`.
- AC: An invalid map file shows an error message and the game does not start.

**US-02 Move (F01.2.1, F07.3.4)**
As a player, I want to move in four directions in real time so that I can explore the map.
- AC: Movement is blocked by blocks, enemies, active bombs, and the map edge.
- AC: Entering an Ice Tile makes the player keep sliding in the last direction until reaching a normal walkable tile or the tile before an obstacle. The facing direction cannot change while sliding, and the slide never passes through a block, bomb, or enemy.

**US-03 Use bombs (F02, F03)**
As a player, I want to place Normal, Pumped, and Remote bombs so that I can destroy blocks and enemies.
- AC: Normal Bomb is selected when a game starts. A selection holds for every later placement until the player picks another type or restarts (F02.3 #1, #2).
- AC: Changing the selection never changes a bomb that is already placed (F02.3 #4).
- AC: A bomb is placed on the player's tile only if capacity remains and the tile is walkable and has no active bomb (F02.3 #5).
- AC: A placed bomb cannot move, except through Bomb Kick (F02.3 #6).
- AC: Normal explodes after 3 s; Pumped after 4.5 s with range +2 (max 7); Remote only on the detonate command and only after the Remote Detonator is picked up. Fuses run in real time (F02.3 #9).
- AC: The HUD shows the selected bomb type (F02.3 #3), and each bomb type has its own glyph on the map (F02.3 #10).
- AC: An explosion lasts 0.5 s, spreads in a plus shape, stops at any block, destroys a Destructible Block it reaches, and destroys a Reinforced Block only if it came from a Pumped Bomb.
- AC: A bomb hit by an explosion detonates immediately and produces exactly one explosion (F02.3 #7, #8); a chain of any length finishes without freezing the game.
- AC: The player can leave a bomb's tile but cannot re-enter it while the bomb is active.

**US-04 Survive (F01.2.2, F01.2.4)**
As a player, I want clear life and respawn rules so that damage feels fair.
- AC: Explosion, boss attack, and enemy contact each cost one life; one activation never damages twice.
- AC: After losing a life the player respawns at the spawn point (or the nearest free walkable tile) and is invulnerable for 1.5 s.
- AC: Zero lives ends the game as `LOSE`.

**US-05 Fight enemies (F05.2)**
As a player, I want enemies that behave predictably so that I can plan around them.
- AC: Exactly 5 Normal Enemies with 1 health each (3 patrol, 2 chase, a group decision).
- AC: A chase enemy patrols until the player is within 3 tiles, chases while in range, and returns to its patrol path when the player leaves.

**US-06 Defeat Mantis (F05.3.1, F05.3.5)**
As a player, I want a boss with readable attacks so that I can find the window to damage it.
- AC: Mantis has 8 health and enters phase 2 at 4 health.
- AC: Every attack shows a warning on its target tiles for 1 s, with direction and target fixed when the warning starts.
- AC: After an attack Mantis cools down for 5 s; it is vulnerable only for the first 4 s of cooldown after Scythe Swipe or Jump Slam.
- AC: Normal and Remote bombs deal 1 damage and Pumped deals 2, only while Mantis is vulnerable.
- AC: The same attack is not chosen twice in a row when another is usable.
- AC: Scythe Swipe, Jump Slam, Spiderling, and Wall Crawl behave as in spec table F05.3.5, including the phase 2 changes.

**US-07 Power up (F06)**
As a player, I want power-ups so that I get stronger during a run.
- AC: Bomb Up, Fire Up, Speed Up, Remote Detonator, and Heart apply their effects with the caps in F06.2.
- AC: A destroyed Destructible Block drops a power-up 30% of the time, with a uniformly random type.
- AC: At least one Remote Detonator is always obtainable.
- AC: Effects survive losing a life and reset on restart. Enemies and explosions do not remove power-ups.

**US-08 Win, lose, and score (F08, F09.4)**
As a player, I want a score and a clear ending so that I know how I did.
- AC: `WIN` when all Normal Enemies and Mantis are defeated and the player reaches the exit.
- AC: `LOSE` when lives reach 0 or the timer reaches 0.
- AC: 100 per Normal Enemy, 500 for Mantis; on `WIN` add 100 per remaining life and 10 per remaining second.
- AC: Score, lives, and timer are visible during play; the final score is shown on both endings.

**US-09 Pause and restart (F09.5, F00.4)**
As a player, I want to pause and restart so that I control the session.
- AC: Pausing freezes enemies, bomb fuses, boss timers, and the game timer; resuming continues from the exact prior state.
- AC: From pause the player can resume, restart, or return to the main menu.
- AC: Restart returns every entity, power-up effect, score, and timer to its initial value.

**Bonus stories**

- **US-B01 GUI:** As a player, I want a graphical window so that the game is easier to read. AC: a JavaFX view plays the full game from the same `GameSnapshot` as the CLI; the CLI still works.
- **US-B02 Bomb Kick:** AC: walking into a bomb kicks it in that direction until it hits an obstacle, entity, or the map edge; its fuse keeps running and it explodes by the normal rules.
- **US-B03 Map Maker:** AC: a player can create or edit a map, the map passes F00.3 validation before it can be played, and maps can be saved and loaded.
- **US-B04 Local Multiplayer:** AC: two players with separate key mappings, lives, and power-ups share one map, score, and timer; `LOSE` when both are out of lives or time is up; `WIN` when all bosses are defeated and one active player reaches the exit.
- **US-B05 Design Patterns:** AC: five patterns are implemented, each with a stated purpose, a reason, and code locations in `ARCHITECTURE.md` and the buklet.
- **US-BXX Difficulty modes:** As a player, I want to pick how hard the game is so that I can learn it and still reach the win screen. AC: after Start Game, a menu offers Creative, Easy, Medium, and Hard, with Hard highlighted; Hard plays every rule of this PRD unchanged. Easy and Medium move Normal Enemies and Hatchlings at 50% and 75% of their speed and give Mantis 4 and 6 health. In Creative the player takes no damage of any kind, the timer does not run, and a win gets no bonus. Restart keeps the mode.

## 5. Functional Requirements

| ID | Requirement | Spec |
| --- | --- | --- |
| FR-00 | Load the map from a file in `config/`, build entities from it, and validate it (14 × 10; exactly 1 player spawn, 5 enemy spawns, 1 boss spawn, 1 exit; spawns on distinct walkable tiles; boss area and exit reachable). | F00 |
| FR-01 | Player with position, direction, lives (3, max 5), bomb capacity (1, max 3), blast range (1, max 5), speed, invulnerability, and remote-unlocked flag. | F01 |
| FR-02 | Three bomb types with selection, capacity accounting, real-time fuses, and a distinct glyph per type. | F02 |
| FR-03 | Explosion propagation with the per-block stopping rules and chain triggering. | F03 |
| FR-04 | Indestructible, Destructible, and Reinforced blocks. | F04 |
| FR-05 | Patrol and chase Normal Enemies; Mantis with four attacks, two phases, and Hatchlings. | F05 |
| FR-06 | Five power-up types with drop, pickup, and cap rules. | F06 |
| FR-07 | White Glacier layout exactly as in the spec, with Ice Tile sliding. | F07.3.4 |
| FR-08 | Score rules and end-of-game bonus. | F08 |
| FR-09 | Menu, the five game states, the parallel game process, game over check, and pause. | F09 |
| FR-10 | Validate every user input; invalid input never crashes the game. | Pedoman 1 |
| FR-B1 to FR-B5 | Bonus features as in the bonus stories above. | B01 to B05 |
| FR-BX | Difficulty modes as in US-BXX. | BXX |

## 6. Non-Functional Requirements

- **Language and build:** Java, built with Gradle; a `Makefile` exposes build, run, test, and clean.
- **Repository layout:** `src/`, `config/`, `doc/`, `Makefile`, and `README.md` sit at the repository root (spec, Milestone 1). `doc/` holds the project documents, the spec, and the PDFs.
- **Concurrency:** input, simulation, and rendering run on separate named threads with no deadlock and no data race on game state.
- **Timing:** every spec duration (fuses, explosion, warning, cooldown, invulnerability) is accurate to within one simulation tick.
- **Modularity:** the game model has no dependency on any view; CLI and GUI are swappable.
- **Observability:** important events are logged through SLF4J to `logs/nangor-blast.log`, never to the game screen.
- **Testability:** each stream's logic is unit-testable without a terminal.
- **Configuration:** tunable values (speeds, tick rate, key bindings) live in `config/`, not in code.
- **Explainability:** every member can explain each class they own at asistensi and the demo, including code written with generative AI (Pedoman 8).

## 7. Scope

- **In scope:** F00 to F09 for White Glacier and Mantis; bonuses B01 to B05 in full; the BXX creativity bonus with four difficulty modes; Milestone 2 deliverables (source release, buklet, log activity).
- **Out of scope:** the other four maps and their bosses, Water, Lava, Laser, Switch, and Gate mechanics, online multiplayer, sound, save games.
- **Done:** Milestone 1 (repository link, class-diagram PDF, task-division PDF, assistant invited).

### Pending decisions

| # | Question | Owner | Resolve by |
| --- | --- | --- | --- |
| 1 | Group number for the buklet cover and the README | Taufiq | 25 Nov |
| 2 | Does one simulation thread plus input and render threads satisfy the concurrency requirement? | Asistensi 2 | 3 Dec |
| 3 | Do Normal Enemies and Hatchlings slide on Ice Tiles? The spec names only the player. | Asistensi 2. Proposed default until then, awaiting Taufiq's confirmation: ice affects the player only | 3 Dec |
| 4 | Must Hatchlings be defeated to win? | Asistensi 2. Proposed default until then, awaiting Taufiq's confirmation: Hatchlings are not `requiredForWin` | 3 Dec |
| 6 | Is the Reinforced Block required on a map that does not contain one? It is built anyway for the Map Maker. | Asistensi 2 | 3 Dec |
| 7 | Base speeds for player, enemies, and Mantis; final key bindings | Team. Proposed values in the code, awaiting Taufiq's confirmation: player 4 tiles/s, Normal Enemy 2 tiles/s, kicked bomb 8 tiles/s | 3 Dec |
| 9 | Do Hatchlings give 100 points each? Mantis can summon them repeatedly, so the score could be farmed. The engine awards each enemy's own `scoreValue`, so the enemy stream decides. | Asistensi 2. Arion proposed 0 points on 29 Nov and the code uses it, awaiting Taufiq's confirmation. F05.3.5 calls a Hatchling a Normal Enemy and F08.1 gives a Normal Enemy 100 points, so a literal reading gives 100 | 3 Dec |
| 10 | What is Mantis's "batas area pertarungan" (F05.3.1 rule 6) and the "dinding arena" path for Wall Crawl? The map marks only the boss spawn `B`. | Asistensi 2. Arion proposed columns 6 to 13 and rows 6 to 9 on 29 Nov and the code uses it, awaiting Taufiq's confirmation. The code also starts the fight when a player enters that area, and Wall Crawl takes the shortest path to a tile next to a wall or the area edge | 3 Dec |
| 11 | On Windows cmd and PowerShell, Lanterna opens its own terminal-emulator window instead of using the console (Linux and macOS use the real terminal). Does this count as a CLI game? | Asistensi 2 | 3 Dec |

Pending: Taufiq records any answers given at Asistensi 1 and closes the matching rows.

### Changes

| Date | Change |
| --- | --- |
| 22 Nov 2026 | Spec v1.2 adopted: F02.3 bomb rules added to US-03 and FR-02; Pedoman 8 added as the explainability requirement. |
| 22 Nov 2026 | Decision 8 resolved: documents live in `doc/` as the spec names it, and `README.md` sits at the repository root. |
| 22 Nov 2026 | Schedule re-planned (option C in `WORKFLOW.md`): feature freeze moved to 30 Nov; every bonus stays in scope. |
| 1 Dec 2026 | Decision 5 resolved by Taufiq: in every game one random reachable Destructible Block hides a Remote Detonator; every other block drops with the 30% chance of F06.3 #7. A map without a reachable Destructible Block needs a placed `r`. |
| 1 Dec 2026 | Main menu: Map Maker (B03) is option 3 and Exit is option 4. |
| 1 Dec 2026 | The GUI draws shapes with smooth movement in place of the CLI glyphs (B01). Taufiq approved the added snapshot data in `core`. |
| 1 Dec 2026 | The GUI is drawn in 2.5D: raised blocks, depth order, shadows, reflections (B01). |
| 3 Dec 2026 | BXX creativity bonus added by Taufiq: Creative, Easy, Medium, and Hard modes (US-BXX); Hard stays the default and the game of the spec. |
