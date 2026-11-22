# Nangor Blast

A real-time Bomberman game for the terminal, written in Java, where one player guides Deeper through White Glacier, defeats the enemies and the boss Mantis, and reaches the exit before time runs out.

Course project for IF2010 Object-Oriented Programming 2026.

## Problem Solved

The course asks for a complete game that demonstrates inheritance, abstract classes and interfaces, polymorphism, generics, exceptions, collections, and concurrency, with at least two design patterns and three SOLID principles. Nangor Blast is that game for map Type D, White Glacier.

## Key Features

Status: the engine, game flow, and terminal view work; players, bombs, enemies, and map rules run as placeholders until their streams land. Live status is in [`TODO.md`](TODO.md).

| Feature | Status |
| --- | --- |
| F00 Initialization, map validation, restart | Initialization and restart done; full map validation pending (W-02) |
| F01 Player: movement, lives, respawn | Placeholder player walks; full rules pending (P-01, P-02) |
| F02 Bombs: Normal, Pumped, Remote | Planned; bomb selection keys and HUD done |
| F03 Explosion and chain reaction | Planned |
| F04 Blocks: Indestructible, Destructible, Reinforced | Placeholder tiles; full rules pending (W-03) |
| F05 Enemies: patrol, chase, boss Mantis | Placeholder enemies stand still; behavior pending (E-01 to E-05) |
| F06 Power-ups | Pickup done in the engine; power-ups pending (W-05) |
| F07 White Glacier map with Ice Tiles | Layout loads exactly as in the spec; Ice sliding pending (W-04) |
| F08 Score | Done |
| F09 Menu, game states, pause | Done |
| B01 GUI (JavaFX) | Code done; blocked by Smart App Control on the lead's laptop (bonus) |
| B02 Bomb Kick | Planned (bonus) |
| B03 Map Maker | Planned (bonus) |
| B04 Local Multiplayer | Planned (bonus) |
| B05 Design Patterns | Planned (bonus) |

## Screenshot or Demo

Not available yet.

## Tech Stack and Rationale

- **Java** — required by the course.
- **Gradle** — build and dependency management through a committed wrapper, so no one installs Gradle by hand.
- **Makefile** — required by the course; wraps the Gradle commands.
- **Lanterna** — real-time keyboard input and screen drawing in the terminal.
- **JavaFX** — the bonus graphical view; simple to add next to the terminal view.
- **SLF4J + Logback** — structured logging to a file without disturbing the game screen.
- **JUnit 5** — unit tests for game rules.

## Installation and Setup

Requirements: a JDK 21 or newer on `PATH`, and GNU make (on Windows: `winget install ezwinports.make`). Gradle downloads itself through the wrapper on the first build. Run every command from the repository root.

```bash
make build     # compile and package into build/install/nangor-blast
make run       # play in the terminal
make run-gui   # play in the JavaFX window (bonus)
make test      # run the JUnit tests
make clean     # remove build output
```

Without make, use the wrapper directly: `./gradlew build installDist -x test` (or `gradlew.bat` on Windows), then `build/install/nangor-blast/bin/nangor-blast` (or `nangor-blast.bat`).

Notes:

- **Windows terminal.** Lanterna cannot drive the Windows console, so from cmd or PowerShell the game opens Lanterna's own terminal window. On Linux and macOS it runs in the terminal you start it from. Force a mode with `--terminal text` or `--terminal window`.
- **JavaFX and Smart App Control.** If Windows Smart App Control is on, it blocks JavaFX's native libraries and `make run-gui` exits with an explanation. The terminal game is not affected.
- **Settings and keys** are in `config/game.properties` (tick rate, map file, player count, key bindings). A bad value stops the program with a message naming it.
- **Logs** go to `logs/nangor-blast.log`, never to the game screen.
- **Long concurrency test:** `./gradlew test -Psoak=60` runs the soak test for 60 seconds (default 2).

Default controls (player 1): `W A S D` or arrow keys to move, `B` or Space to place a bomb, `N` / `E` / `R` to select the Normal / Pumped / Remote bomb, `Q` to detonate Remote Bombs, `P` or Esc to pause.

## Team and Task Division

| NIM | Name | Stream |
| --- | --- | --- |
| 18225018 | Taufiq Muhammad Arif | Lead · Engine & Integration (game loop, game flow, score, CLI view, JavaFX view, integration) |
| 18225036 | Arthuro Araf | Player & Arsenal (player, bombs, explosion, Bomb Kick, multiplayer) |
| 18225030 | Arion Togi Mindo Napitupulu | Enemies (normal enemies, boss Mantis, Hatchlings) |
| 18225098 | Vinandiar Firdausiyah | World & Editor (map, validation, blocks, Ice Tile, power-ups, Map Maker) |

Details: [`TASK-DIVISION.md`](TASK-DIVISION.md).

## Project Documents

| Document | Purpose |
| --- | --- |
| [`PRD.md`](PRD.md) | Scope, user stories, acceptance criteria |
| [`ARCHITECTURE.md`](ARCHITECTURE.md) | Stack, structure, concepts and patterns, implementation plan |
| [`CLASS-DIAGRAM.md`](CLASS-DIAGRAM.md) | Class diagrams of the game objects (Milestone 1) |
| [`TODO.md`](TODO.md) | Task tracker |
| [`WORKFLOW.md`](WORKFLOW.md) | Schedule, branches, definition of done |
| [`DESIGN.md`](DESIGN.md) | Glyphs, colors, screen layout |
| [`CLAUDE.md`](../CLAUDE.md) | Instructions for coding agents |
| [`IF2010 Spesifikasi Tugas Besar.md`](IF2010%20Spesifikasi%20Tugas%20Besar.md) | Course specification |
