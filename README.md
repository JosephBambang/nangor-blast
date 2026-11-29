# Nangor Blast

A real-time Bomberman game for the terminal, written in Java, where one player guides Deeper through White Glacier, defeats five enemies and the boss Mantis, and reaches the exit before the 300-second timer runs out.

Course project for IF2010 Object-Oriented Programming 2026, map Type D (White Glacier). Group number: pending.

## Problem Solved

The course asks for a complete game that demonstrates inheritance, abstract classes and interfaces, polymorphism, generics, exceptions, collections, and concurrency, with at least two design patterns and three SOLID principles that every member can explain at the demo. Nangor Blast is that game. It separates the game model from its views, so the same rules run in a terminal and in a JavaFX window.

## Key Features

Status on 29 Nov 2026: the engine, game flow, score, terminal view, and JavaFX view are built; the floor, exit, and three block classes are built and unit-tested; the five Normal Enemies and the boss Mantis run in the game. Players, bombs, the map loader, and map rules run as placeholders in `nangorblast.engine.stub` until each stream replaces them in `engine.Wiring`. Live status is in [`doc/TODO.md`](doc/TODO.md).

| Feature | Status |
| --- | --- |
| F00 Initialization, map validation, restart | Initialization and restart done; full map validation pending (W-02) |
| F01 Player: movement, lives, respawn | Placeholder player walks; full rules pending (P-01, P-02) |
| F02 Bombs: Normal, Pumped, Remote | Bomb selection keys, HUD, and one glyph per bomb type (`o`, `O`, `@`) done; bombs pending (A-01 to A-03) |
| F03 Explosion and chain reaction | Pending (A-04) |
| F04 Blocks: Indestructible, Destructible, Reinforced | Block rules done and unit-tested (W-03); the game shows them once the map loader is wired (W-01); hidden power-ups pending (W-05) |
| F05 Enemies: patrol, chase, boss Mantis | Five Normal Enemies done: 3 patrol and 2 chase within 3 tiles (E-01, E-02). Mantis done with two phases and four attacks (E-03 to E-05); it can be defeated once bombs exist (A-01, A-04) |
| F06 Power-ups | Pickup done in the engine; power-ups pending (W-05) |
| F07 White Glacier map with Ice Tiles | Layout loads exactly as in the spec; Ice sliding pending (W-04) |
| F08 Score | Done |
| F09 Menu, game states, pause | Done |
| B01 GUI (JavaFX) | Runs with `make run-gui`; every screen is checked by `GuiRendererTest`; final check with the real streams after I-01 |
| B02 Bomb Kick | Pending |
| B03 Map Maker | Pending |
| B04 Local Multiplayer | Pending; the second keymap is already in `config/game.properties` |
| B05 Design Patterns | MVC, State, Observer, Command, Factory, and Strategy (`EnemyBehavior`, `AttackPattern`) implemented; final audit after I-02 |

## Screenshot or Demo

The JavaFX view on 22 Nov 2026, with placeholder enemies until the enemy stream lands:

![White Glacier in the JavaFX view](doc/screenshots/gui-game.png)

`make test` redraws every GUI screen into `build/gui-snapshots/` (main menu, How to Play, game, pause, game over).

## Tech Stack and Rationale

| Tool | Version | Role and reason |
| --- | --- | --- |
| Java | Bytecode target 21 | Required by the course. Builds on any JDK 21 or newer. |
| Gradle | 9.9.1 (wrapper) | Build and dependency management through the committed wrapper, so nobody installs Gradle by hand. |
| GNU make | Any | Required by the course; the `Makefile` wraps the Gradle commands. |
| Lanterna | 3.1.5 | Real-time keyboard input and screen drawing in the terminal. |
| JavaFX | 21.0.13 | The bonus graphical view. It reads the same `GameSnapshot` as the terminal view and needs no game loop of its own. |
| SLF4J and Logback | 2.0.17 and 1.5.38 | Logging to `logs/nangor-blast.log` without writing to the game screen. |
| JUnit | 6.0.3 (Jupiter) | Unit tests for game rules, run without a terminal. |

## Installation and Setup

Requirements: a JDK 21 or newer on `PATH`, and GNU make (on Windows: `winget install ezwinports.make`). Gradle downloads itself through the wrapper on the first build. Run every command from the repository root.

```bash
make build     # compile and package into build/install/nangor-blast
make run       # play in the terminal
make run-gui   # play in the JavaFX window (bonus)
make test      # run the JUnit tests
make clean     # remove build output
```

Without make, use the wrapper directly: `./gradlew build installDist -x test` (or `gradlew.bat` on Windows), then `build/install/nangor-blast/bin/nangor-blast` (or `nangor-blast.bat`). `./gradlew test -Psoak=60` runs the concurrency soak test for 60 seconds (default 2).

Command-line options: `--gui` opens the JavaFX window, `--terminal auto|text|window` picks the terminal mode, and `--config FILE` loads another settings file.

Notes:

- **Windows terminal.** Lanterna cannot drive the Windows console, so from cmd or PowerShell the game opens Lanterna's own terminal window. On Linux and macOS it runs in the terminal you start it from. Force a mode with `--terminal text` or `--terminal window`.
- **JavaFX and Smart App Control.** If Windows Smart App Control is on, it blocks JavaFX's native libraries and `make run-gui` exits with an explanation. The terminal game is not affected.
- **Settings and keys** are in `config/game.properties` (tick rate, map file, player count, key bindings). A bad value stops the program with a message naming it.
- **Logs** go to `logs/nangor-blast.log`, never to the game screen.

Default controls (player 1): `W A S D` or arrow keys to move, `B` or Space to place a bomb, `N`, `E`, `R` to select the Normal, Pumped, or Remote bomb, `Q` to detonate Remote Bombs, `P` or Esc to pause.

## Team and Task Division

| NIM | Name | Stream |
| --- | --- | --- |
| 18225018 | Taufiq Muhammad Arif | Lead. Engine & Integration: game loop, game flow, score, CLI view, JavaFX view, integration |
| 18225036 | Arthuro Araf | Player & Arsenal: player, bombs, explosion, Bomb Kick, multiplayer |
| 18225030 | Arion Togi Mindo Napitupulu | Enemies: normal enemies, boss Mantis, Hatchlings |
| 18225098 | Vinandiar Firdausiyah | World & Editor: map, validation, blocks, Ice Tile, power-ups, Map Maker |

Details: [`doc/TASK-DIVISION.md`](doc/TASK-DIVISION.md).

## Project Documents

| Document | Contents |
| --- | --- |
| [`doc/PRD.md`](doc/PRD.md) | Scope, user stories, acceptance criteria, pending decisions |
| [`doc/ARCHITECTURE.md`](doc/ARCHITECTURE.md) | Stack, repository layout, packages, threading, concepts and patterns, implementation plan |
| [`doc/CLASS-DIAGRAM.md`](doc/CLASS-DIAGRAM.md) | Class diagrams; the source for every class name |
| [`doc/TODO.md`](doc/TODO.md) | Task tracker with due dates |
| [`doc/WORKFLOW.md`](doc/WORKFLOW.md) | Schedule, fallback rule, code conventions, branches, commits, definition of done, rules for coding agents |
| [`doc/DESIGN.md`](doc/DESIGN.md) | Glyphs, colors, screen layout |
| [`doc/TASK-DIVISION.md`](doc/TASK-DIVISION.md) | Task division submitted for Milestone 1 |
| [`skills/verify-feature/SKILL.md`](skills/verify-feature/SKILL.md) | Procedure for checking a task before it is marked Done |
| [`skills/integration-check/SKILL.md`](skills/integration-check/SKILL.md) | Manual test script for the integration checkpoints I-01, I-02, I-03 |
| [`doc/IF2010_Spesifikasi_Tugas_Besar.md`](doc/IF2010_Spesifikasi_Tugas_Besar.md) | Course specification |
