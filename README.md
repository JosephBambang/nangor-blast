# Nangor Blast

A real-time Bomberman game for the terminal, written in Java, where one player guides Deeper through White Glacier, defeats five enemies and the boss Mantis, and reaches the exit before the 300-second timer runs out.

Course project for IF2010 Object-Oriented Programming 2026, map Type D (White Glacier). Group number: pending.

## Problem Solved

The course asks for a complete game that demonstrates inheritance, abstract classes and interfaces, polymorphism, generics, exceptions, collections, and concurrency, with at least two design patterns and three SOLID principles that every member can explain at the demo. Nangor Blast is that game. It separates the game model from its views, so the same rules run in a terminal and in a JavaFX window.

## Key Features

Status on 1 Dec 2026: every mandatory feature and bonus is in the code with unit tests, and the placeholders are gone. The manual integration check with the real streams is still open. Live status is in [`doc/TODO.md`](doc/TODO.md).

| Feature | Status |
| --- | --- |
| F00 Initialization, map validation, restart | Done |
| F01 Player: movement, lives, respawn | Done |
| F02 Bombs: Normal, Pumped, Remote | Done; one glyph per bomb type (`o`, `O`, `@`) |
| F03 Explosion and chain reaction | Done |
| F04 Blocks: Indestructible, Destructible, Reinforced | Done |
| F05 Enemies: patrol, chase, boss Mantis | Done: 3 patrol and 2 chase enemies, Mantis with two phases and four attacks |
| F06 Power-ups | Done; one block per game hides a Remote Detonator |
| F07 White Glacier map with Ice Tiles | Done; the layout is exactly the one in the spec |
| F08 Score | Done |
| F09 Menu, game states, pause | Done |
| B01 GUI (JavaFX) | Done; runs with `make run-gui`, with drawn characters and smooth movement; every screen is checked by `GuiRendererTest` |
| B02 Bomb Kick | Done; walking into a bomb kicks it |
| B03 Map Maker | Done; main menu option 3, three save slots in `config/custom-1.map` to `custom-3.map` |
| B04 Local Multiplayer | Done; set `players=2` in `config/game.properties` |
| B05 Design Patterns | Done: MVC, State, Strategy, Factory, Observer, Command |
| BXX Difficulty modes | Done; after Start Game choose Creative, Easy, Medium, or Hard (Enter plays Hard, the game of the spec) |

## Screenshot or Demo

The JavaFX view on 1 Dec 2026:

![White Glacier in the JavaFX view](doc/screenshots/gui-game.png)

`make test` redraws every GUI screen into `build/gui-snapshots/` (main menu, How to Play, game, pause, game over, Map Maker).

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

Default controls (player 1): `W A S D` or arrow keys to move, `B` or Space to place a bomb, `N`, `E`, `R` to select the Normal, Pumped, or Remote bomb, `Q` to detonate Remote Bombs, `P` or Esc to pause. Walking into a bomb kicks it.

Player 2 (co-op, `players=2`): arrow keys to move, Enter to place a bomb, `7`, `8`, `9` to select the bomb, `0` to detonate. Use the JavaFX window for co-op: a terminal reports only the last held key, so in the terminal two players cannot hold movement keys at the same time.

Modes: Start Game asks for the mode. Creative: no damage and no time limit, for trying the whole map. Easy and Medium: enemies at 50% and 75% speed, Mantis with 4 and 6 health. Hard: the rules of the spec.

Map Maker: arrow keys move the cursor, Space or Enter paints, `Q` and `E` change the brush, `1` to `3` pick the slot, `S` saves, `L` loads, `V` checks the map, `N` starts an empty room, `P` saves the map and asks for the mode, Esc returns to the menu.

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
