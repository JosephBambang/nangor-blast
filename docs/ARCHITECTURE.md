# ARCHITECTURE — Nangor Blast

Technical plan derived from `PRD.md`. The lead's stream (C-01 to C-07, B-01) is implemented; the other streams run as stubs in `nangorblast.engine.stub` until their tasks land. Task IDs are reused in `TODO.md`.

## Technical Stack

| Area | Choice | Status |
| --- | --- | --- |
| Language | Java, bytecode target 21 (`options.release = 21`) | Builds on any JDK 21+; the lead's machine has JDK 26 |
| Build | Gradle 9.9.1 through the committed wrapper (`gradlew`), Kotlin DSL `build.gradle.kts` | Done (C-01) |
| Task runner | `Makefile` calling `gradlew` (`build`, `run`, `run-gui`, `test`, `clean`); picks `gradlew.bat` on Windows | Done; each member must install GNU make (`winget install ezwinports.make` on Windows) |
| Terminal I/O | Lanterna 3.1.5 | Done. Lanterna has no native Windows console backend: on Windows it opens its own terminal-emulator window; on Linux and macOS it uses the real terminal |
| GUI (bonus) | JavaFX 21.0.13 (Canvas + `AnimationTimer`) as plain dependencies with an OS classifier | Done. The `org.openjfx.javafxplugin` plugin was dropped to avoid a plugin dependency on Gradle 9 |
| Logging | SLF4J 2.0.17 + Logback 1.5.38, file appender only (`logs/nangor-blast.log`) | Done |
| Tests | JUnit 6.0.3 (Jupiter API) | Done; JUnit 6 is the current line of JUnit 5's Jupiter API |
| Hosting | GitHub `JosephBambang/nangor-blast` | Exists |

## System Structure

### Layers (MVC)

```text
input (keys) ──Command──▶ engine (controller) ──mutates──▶ model (core + streams)
                               │
                               └──publishes GameSnapshot──▶ view.cli / view.gui
```

- **Model** — game state and rules. No dependency on Lanterna or JavaFX.
- **Controller** — the `engine` package: game loop, state machine, command dispatch.
- **View** — renders an immutable `GameSnapshot`. A view never mutates the model.

### Packages and ownership

Root package: `nangorblast`, under `src/main/java/`. Tests mirror it under `src/test/java/`.

| Package | Owner | Responsibility |
| --- | --- | --- |
| `core` | Taufiq | Shared contracts only: `Position`, `Direction`, `Grid<T>`, `Entity`, `EntityKind`, `SpriteId`, `Tile`, `TileReaction`, `MoveEffect`, `DamageSource`, `DamageKind`, `BombType`, role interfaces `PlayerAgent`, `PowerUpReceiver`, `Hostile`, `Collectible`, `GameWorld`, `GameEvent`, `EventBus`, events in `core.event.Events`, `Command`, `InputEvent`, `InputSource`, `View`, `GameSnapshot`, `GameState`, `Rules`, `MapData`, `MapLoader`, `MapValidator`, `PlayerFactory`, `EnemyFactory`, `GameSystem`, exceptions. |
| `engine` | Taufiq | `Game` (model, implements `GameWorld`), `GameLoop`, `Runner`, `GameSession` and its states, `GameInitializer`, `ScoreKeeper`, `GameTimer`, `EndCondition`, `SnapshotBuilder`, `GameConfig`, `Wiring`; temporary stubs in `engine.stub`. |
| `input` | Taufiq | Key bindings → `Command` objects. |
| `view.cli` | Taufiq | Lanterna renderer, HUD, menu, how-to-play, pause, and end screens. |
| `player` | Arthuro | `Player`, movement, lives, invulnerability, respawn. |
| `bomb` | Arthuro | `Bomb` hierarchy, `BombFactory`, `Explosion`, propagation, chain reaction, Bomb Kick. |
| `enemy` | Arion | `Enemy` hierarchy, behaviors, boss framework, `Mantis`, `Hatchling`. |
| `view` | Taufiq | `Palette` (DESIGN.md glyphs and colors) and `HudText`, shared by both views. |
| `view.gui` | Taufiq | JavaFX view. |
| `world` | Vinandiar | Map loader, validator, tiles, blocks, Ice Tile, power-ups. |
| `editor` | Vinandiar | Map Maker. |

**Boundary rule.** A stream package may import `nangorblast.core` and its own package, nothing else. Only `engine` wires concrete classes together. This is what lets four people work without waiting on each other; the one shared dependency is `core`, which is written first and then frozen.

### Threading model

| Thread name | Job | Shared data |
| --- | --- | --- |
| `input` | Polls the terminal for keys (`Runner`) | Writes `InputEvent`s to a `ConcurrentLinkedQueue` |
| `game-loop` | Fixed-timestep tick (`GameLoop`): handle up to 32 queued keys → player → enemies and boss → bombs, explosions, power-ups, effects → contacts → end check | Sole writer of game state |
| `render` | Draws the latest snapshot at `render.fps` (`ScheduledExecutorService`) | Reads `AtomicReference<GameSnapshot>` |

- Only `game-loop` mutates the model, so no locks are needed on game state and deadlock is impossible by construction.
- Keys become `Command`s on the `game-loop` thread (`GameSession.dispatch`), so the input thread never touches the model.
- Each tick ends by publishing a new immutable `GameSnapshot`.
- `PAUSED` stops the tick's time advance; fuses, cooldowns, and the timer are all driven by tick delta time, so they freeze together.
- At most 32 keys are handled per tick, so an input flood delays keys but never stalls the simulation.
- Chain explosions are resolved with a work queue and a visited set inside one tick, which bounds the chain (bomb stream).
- Tick rate and render rate come from `config/game.properties` (30 ticks/s, 20 frames/s).
- In the GUI, the JavaFX application thread does the `input` and `render` jobs; `game-loop` is unchanged.
- Whether this model meets the course's concurrency requirement is to be confirmed at Asistensi 1 (PRD pending #2).

### Cross-stream interaction

Streams never call each other. They interact in four ways:

1. **Queries and mutations through `GameWorld`** (interface in `core`, implemented by `engine.Game`): `tileAt`, `isWalkable`, `isBlocked(p, mover)`, `entitiesAt`, `entities(kind)`, `players()`, `spawn`, `destroyBlock`, `damageAt(p, source)`, `nearestFreeTile`, `exitPosition`, `nextActivationId`, `random`, `events`.
2. **Events through `EventBus`** (`core.event.Events`): `BombPlaced`, `BombExploded`, `BlockDestroyed`, `EnemyDefeated`, `PlayerDamaged`, `PlayerRespawned`, `PowerUpCollected`, `BossPhaseChanged`, `GameEnded`. The score keeper and the event logger subscribe.
3. **Polymorphic hooks on `Entity` and `Tile`**: `Entity.blocks(mover)`, `Entity.onHit(source, world)`, `Tile.onExplosion(source)`, `Tile.onEnter(entity)`, `Tile.afterDestroyed()`.
4. **Role queries** instead of `instanceof`: `Entity.asPlayer()`, `asHostile()`, `asCollectible()` return the entity itself when it plays the role.

Rules the engine owns, so no stream needs to: entities update in `EntityKind` order (F09.3); after the updates, a player sharing a tile with a `Hostile` that `dealsContactDamage()` is hit with an `ENEMY_CONTACT` source, and a `Collectible` on a player's tile is collected (F06.3 #1, #3); inactive entities are removed; then the end check runs (F09.4).

Each stream plugs in through one `core` factory interface, wired in `engine.Wiring`: `MapLoader` and `MapValidator` (world), `PlayerFactory` (player), `EnemyFactory` (enemy), and any number of `GameSystem`s that subscribe to events when a game starts (for example the power-up drop).

Examples: the explosion (bomb stream) asks each `Tile` how it reacts instead of knowing block classes; the Ice Tile (world stream) returns `MoveEffect.SLIDE` from `Tile.onEnter` instead of touching `Player`; a `PumpedBomb` explosion returns `breaksReinforced() == true` and `bossDamage() == 2` from `DamageSource`.

**Testing a stream alone.** `src/test/java/nangorblast/core/fake/FakeWorld` is a small `GameWorld` built from strings such as `"#..D#"`; streams test against it, since they may not import `engine`.

### Class diagram

The class diagrams live in [`CLASS-DIAGRAM.md`](CLASS-DIAGRAM.md), the source for the Milestone 1 PDF: a package overview, the `core` contracts, the engine and views as implemented, and one diagram per stream with planned classes marked. Each owner updates their own diagram when their classes change.

### Required concepts → where they live

| Concept | Where |
| --- | --- |
| Inheritance | `Entity` → `Enemy` → `BossEnemy` → `Mantis`; `Bomb` → three types; `Block` → three types; **`MenuState` → `MainMenu`, `Paused`, `GameOver`; `NangorBlastException` → three exceptions** |
| Abstract class / interface | `Entity`, `Bomb`, `Enemy`, `BossEnemy`, `Block`, **`MenuState`** (abstract); `Tile`, `EnemyBehavior`, `AttackPattern`, **`Command`, `View`, `InputSource`, `GameWorld`, `PlayerAgent`, `Hostile`, `Collectible`, `DamageSource`, `SessionState`** (interfaces) |
| Polymorphism | `Tile.onExplosion` and `Tile.onEnter` per tile type; `DamageSource.bossDamage` and `breaksReinforced` per bomb type; `AttackPattern` per attack; **`Entity.update`, `blocks`, `onHit`, `sprite`; `SessionState.handle` per screen; `Command.execute` per command** |
| Generics | **`Grid<T>`; `EventBus.subscribe(Class<E>, Listener<? super E>)` with `E extends GameEvent`; `Optional<PlayerAgent>` role queries** |
| Exceptions | **`MapLoadException` (I/O, bad symbol), `InvalidMapException` (fails F00.3), `InvalidConfigException` (bad `config/game.properties`), all under `NangorBlastException`** |
| Collections | **`EnumMap<EntityKind, List<Entity>>` in `Game`; `ConcurrentLinkedQueue<InputEvent>`; `Map<InputEvent, Binding>` key bindings; `ArrayDeque` + `HashSet<Position>` BFS in `Game.nearestFreeTile`**; `Deque` for chain explosions (A-04) |
| Concurrency | **Three named threads `input`, `game-loop`, `render`; `ConcurrentLinkedQueue`, `AtomicReference<GameSnapshot>`, `ScheduledExecutorService`, `CountDownLatch`, `volatile` stop flag (`engine.GameLoop`, `engine.Runner`)** |

Bold entries are implemented and covered by tests; the rest arrive with the stream tasks.

### Design patterns

| Pattern | Use | Package | Code (implemented parts in bold) |
| --- | --- | --- | --- |
| MVC | Overall structure; makes CLI and GUI swappable | all | **Model `engine.Game`; controller `engine.GameSession` + `GameLoop`; views `view.cli.CliView`, `view.gui.GuiLauncher`, both reading `core.GameSnapshot`** |
| State | Screens and `GameState` transitions; boss attack cycle `IDLE → WARNING → ATTACKING → COOLDOWN` | `engine`, `enemy` | **`engine.SessionState`, `engine.MenuState`, `engine.States` (`MainMenu`, `HowToPlay`, `Playing`, `Paused`, `GameOver`)**; boss cycle in E-03 |
| Strategy | `EnemyBehavior` (patrol, chase); `AttackPattern` (Mantis attacks) | `enemy` | E-01 to E-05 |
| Factory | Stream factories behind `core` interfaces; `TileFactory` from map symbols; `BombFactory` from the selected `BombType` | `core`, `world`, `bomb` | **`core.PlayerFactory`, `core.EnemyFactory`, `core.MapLoader` wired in `engine.Wiring`**; tile and bomb factories in W-01, A-01 |
| Observer | `EventBus` decouples score, logging, and power-up drops from game logic | `core`, `engine` | **`core.EventBus`, `engine.ScoreKeeper`, `engine.EventLogger`** |
| Command | Each input becomes a `Command` carrying a player ID; enables remapping and two-player keymaps | `input`, `core` | **`core.Command`, `input.Commands`, `input.KeyBindings`, executed in `engine.Game.execute`** |

### SOLID

| Principle | Application |
| --- | --- |
| Single Responsibility | One package per concern; loader, validator, and renderer are separate classes |
| Open/Closed | A new tile, attack, bomb, or view is a new class; `engine` is not edited |
| Liskov Substitution | Any `Bomb`, `Tile`, or `Enemy` subtype works wherever the base type is used; `Hatchling` is a valid `NormalEnemy` |
| Interface Segregation | Streams receive the narrow `GameWorld` view they need, not the whole `Game` |
| Dependency Inversion | Streams depend on `core` interfaces; `engine` injects implementations |

## Implementation Plan

Points are rough effort estimates (1 ≈ half a day). Phase dates are in `WORKFLOW.md`. Every stream task depends only on `C-02` and on earlier tasks of the same owner.

### Engine & Integration — Taufiq

| ID | Step | Pts | Depends on | Completion criteria |
| --- | --- | --- | --- | --- |
| C-01 | Gradle scaffold, wrapper, `Makefile`, folders `src/ config/ docs/` | 1 | — | `make build`, `make run`, `make test`, `make clean` work on a clean clone. |
| C-02 | `core` contracts plus a runnable skeleton with stub streams | 3 | C-01 | All types in the `core` row above compile; the skeleton starts and draws an empty map; each stream has a fake to test against. |
| C-03 | Game loop and threads | 3 | C-02 | Named threads run; commands drain in order; a snapshot is published every tick; a 60 s soak test shows no deadlock. |
| C-04 | Game state machine, initialization, restart | 2 | C-03 | F00.2 steps run in order; restart restores every initial value (F00.4); all five states are reachable. |
| C-05 | Score, timer, win/lose check | 1 | C-04 | F08 table values are awarded; the bonus applies only on `WIN`; timer 0 gives `LOSE`. |
| C-06 | CLI renderer and HUD | 2 | C-02 | The map renders with the `DESIGN.md` glyphs; lives, score, timer, and selected bomb are shown; no flicker. |
| C-07 | Input mapping; menu, how-to-play, pause, and end screens | 2 | C-04 | Menu rules F09.1.2 pass; pause freezes all timers; resume, restart, and back-to-menu work. |
| B-01 | JavaFX view | 5 | C-02 | The full game is playable in a window from the same `GameSnapshot`; the CLI still works. |
| B-05 | Pattern audit: five patterns documented with code locations | 1 | I-02 | The table above matches the code; text is ready for the buklet. |

### Player & Arsenal — Arthuro

| ID | Step | Pts | Depends on | Completion criteria |
| --- | --- | --- | --- | --- |
| P-01 | Player entity, movement, collision | 2 | C-02 | Moves at its speed; blocked by blocks, enemies, active bombs, and edges; applies a tile's `MoveEffect`. |
| P-02 | Lives, damage, invulnerability, respawn | 2 | P-01 | One life per activation; 1.5 s invulnerability; nearest-free-tile respawn; power-up effects kept. |
| A-01 | Bomb base, Normal Bomb, placement and capacity | 2 | C-02 | 3 s fuse; capacity decreases on placement and returns after the explosion; no re-entry onto an active bomb. |
| A-02 | Pumped Bomb and bomb selection | 1 | A-01 | 4.5 s fuse; range +2 capped at 7; selection persists until changed. |
| A-03 | Remote Bomb and detonate | 1 | A-01 | Usable only when unlocked; no fuse; detonate triggers all of the owner's remote bombs. |
| A-04 | Explosion propagation, damage, chain reaction | 3 | A-01 | All 14 rules of F03.2 pass unit tests; a chain across every bomb on the map resolves in one tick. |
| B-02 | Bomb Kick | 2 | A-04 | The bomb slides until blocked; its fuse keeps running; it still explodes correctly. |
| B-04 | Local multiplayer (co-op) | 2 | P-02 | Two players with separate keymaps, lives, and power-ups; shared score and timer; win/lose per B04. |

### Enemies — Arion

| ID | Step | Pts | Depends on | Completion criteria |
| --- | --- | --- | --- | --- |
| E-01 | Enemy base and patrol behavior | 2 | C-02 | Follows a defined path; dies to any explosion; contact damages the player. |
| E-02 | Chase behavior | 2 | E-01 | `PATROL ↔ CHASE` switches at 3 tiles; returns to its path after losing the player. |
| E-03 | Boss framework | 3 | E-01 | Warning 1 s → attack → cooldown 5 s; vulnerable for the first 4 s after flagged attacks; phase 2 at half health; no immediate repeat; attacks stop at blocks. |
| E-04 | Mantis: Scythe Swipe and Jump Slam | 2 | E-03 | Areas and durations match F05.3.5 in both phases. |
| E-05 | Mantis: Spiderling (Hatchlings) and Wall Crawl | 2 | E-03 | 3 Hatchlings (4 in phase 2) spawn on free tiles and chase; Wall Crawl repositions, then swipes in phase 2. |

### World & Editor — Vinandiar

| ID | Step | Pts | Depends on | Completion criteria |
| --- | --- | --- | --- | --- |
| W-01 | Map file format, loader, spawn data | 2 | C-02 | `config/white-glacier.map` loads to the exact spec layout; an unknown symbol throws `MapLoadException`. |
| W-02 | Map validation | 3 | W-01 | Each F00.3 rule has a failing test map; boss area and exit reachability are checked; an invalid map yields an error and no game. |
| W-03 | Tiles and blocks | 2 | C-02 | The three block types follow F04; a destroyed block becomes walkable. |
| W-04 | Ice Tile sliding | 2 | W-03 | The slide continues to the first normal tile or stops before an obstacle; no direction change mid-slide; bombs are unaffected. |
| W-05 | Power-ups | 2 | W-03 | Five effects with caps; 30% drop; a guaranteed Remote Detonator; only players can pick up. |
| B-03 | Map Maker with save and load | 4 | W-02 | Create or edit a map, validate it, save it, load it, and play it. |

### Integration and deliverables

| ID | Step | Owner | Depends on | Completion criteria |
| --- | --- | --- | --- | --- |
| M-01 | Schedule Asistensi 1 with the assistant | Taufiq | — | Time agreed at least 24 h ahead. |
| M-02 | Asistensi 1 | All | M-01 | Held by 16 Nov; pending PRD questions answered; every attendee submits the form within 1 h. |
| M-03 | Invite the assistant to the repository | Taufiq | — | Invitation accepted. |
| M-04 | Class-diagram PDF | All, merged by Taufiq | C-02 | `CLASS-DIAGRAM.md` exported to `docs/class-diagram.pdf`. |
| M-05 | Task-division PDF | Taufiq | — | `docs/TASK-DIVISION.md` exported to `docs/`. |
| M-06 | Submit Milestone 1 | Taufiq | M-03, M-04, M-05, C-01 | Form submitted by 17 Nov 20.10; tag `milestone-1`. |
| I-01 | Integration checkpoint 1 (MVP) | Taufiq + all | C-03–C-07, P-01, P-02, A-01, A-04, E-01, W-01, W-03 | One build on `develop` is playable from menu to `WIN` or `LOSE` (22 Nov). |
| I-02 | Integration checkpoint 2 (feature freeze) | Taufiq + all | all Must tasks | Every PRD acceptance criterion for US-01…US-09 passes (28 Nov). |
| M-07 | Asistensi 2 | All | I-02 | Held by 3 Dec; forms submitted. |
| I-03 | Final integration test | All | I-02, bonuses | Full manual test script passes with bonuses on; no known crash. |
| M-08 | Buklet (A5, ≤15 pages, PDF) | All; editor pending | I-02 | Contains every item listed in the spec's Buklet section. |
| M-09 | Log activity | All, merged by Taufiq | — | One document with a table per member in the spec format. |
| M-10 | Release `v1.0.0` and submit Milestone 2 | Taufiq | I-03, M-08, M-09 | Release holds source, buklet, and log; repo public; form submitted before 4 Dec 20.10. |
