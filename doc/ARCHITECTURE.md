# Architecture: Nangor Blast

Technical plan derived from `PRD.md`. Every stream is implemented; on 1 Dec the lead took over the open tasks of Player & Arsenal and World & Editor under the fallback rule in `WORKFLOW.md`. Class names follow `CLASS-DIAGRAM.md`. Task IDs are reused in `TODO.md`.

## Technical Stack

| Area | Choice | Status |
| --- | --- | --- |
| Language | Java, bytecode target 21 (`options.release = 21`) | Builds on any JDK 21 or newer; the lead's machine has JDK 26 |
| Build | Gradle 9.9.1 through the committed wrapper (`gradlew`), Kotlin DSL `build.gradle.kts` | Done (C-01) |
| Task runner | `Makefile` calling `gradlew` (`build`, `run`, `run-gui`, `test`, `clean`); picks `gradlew.bat` on Windows | Done (C-01); every target verified on 22 Nov with GNU make 4.4.1. Each member installs GNU make (`winget install ezwinports.make` on Windows) |
| Terminal I/O | Lanterna 3.1.5 | Done. Lanterna has no native Windows console backend: on Windows it opens its own terminal-emulator window; on Linux and macOS it uses the real terminal |
| GUI (bonus) | JavaFX 21.0.13 (Canvas and `AnimationTimer`) as plain dependencies with an OS classifier | Runs on the lead's laptop (22 Nov); `GuiRendererTest` draws every screen off-screen. The `org.openjfx.javafxplugin` plugin was dropped to avoid a plugin dependency on Gradle 9; the launcher and the test JVM both pass `--enable-native-access=ALL-UNNAMED` |
| Logging | SLF4J 2.0.17 and Logback 1.5.38, file appender only (`logs/nangor-blast.log`) | Done |
| Tests | JUnit 6.0.3 (Jupiter API) | Done; 359 tests pass on 3 Dec |
| Hosting | GitHub `JosephBambang/nangor-blast` | Exists; must be public by 4 Dec |

No other dependency is added without the lead's approval.

## System Structure

### Repository layout

```text
README.md        # Overview, build and run steps, team, feature status
Makefile         # build, run, run-gui, test, clean (wraps gradlew)
build.gradle.kts # Gradle build; wrapper in gradle/, gradlew, gradlew.bat
config/          # game.properties (settings, keys) and white-glacier.map
doc/             # Project documents, course spec, Milestone PDFs, log activity
skills/          # Project skills for coding agents (verify-feature)
src/
  main/java/nangorblast/
    Main.java    # Entry point: --gui, --terminal auto|text|window, --config FILE
    core/        # Shared contracts only. Owner: Taufiq. Frozen after Phase 0.
    engine/      # Game loop, threads, state machine, init, score, timer. Owner: Taufiq.
    input/       # Key bindings to Command objects. Owner: Taufiq.
    view/        # Palette and HUD text shared by both views. Owner: Taufiq.
    view/cli/    # Lanterna renderer and screens. Owner: Taufiq.
    view/gui/    # JavaFX view (bonus). Owner: Taufiq.
    player/      # Player rules. Owner: Arthuro.
    bomb/        # Bombs and explosions. Owner: Arthuro.
    enemy/       # Normal enemies, boss framework, Mantis. Owner: Arion.
    world/       # Map loading, validation, tiles, blocks, power-ups. Owner: Vinandiar.
    editor/      # Map Maker (bonus). Owner: Vinandiar.
  main/resources/logback.xml
  test/java/nangorblast/   # Mirrors main; core/fake/FakeWorld for stream tests
```

### Layers (MVC)

```text
input (keys) ──Command──▶ engine (controller) ──mutates──▶ model (core + streams)
                               │
                               └──publishes GameSnapshot──▶ view.cli / view.gui
```

- **Model:** game state and rules. No dependency on Lanterna or JavaFX.
- **Controller:** the `engine` package: game loop, state machine, command dispatch.
- **View:** renders an immutable `GameSnapshot`. A view never mutates the model.

### Packages and ownership

Root package `nangorblast`, under `src/main/java/`. Tests mirror it under `src/test/java/`. Every class is drawn in `CLASS-DIAGRAM.md`.

| Package | Owner | Classes |
| --- | --- | --- |
| `core` | Taufiq | Shared contracts only: `Position`, `Direction`, `Grid<T>`, `Entity`, `EntityKind`, `SpriteId`, `Tile`, `TileReaction`, `MoveEffect`, `DamageSource`, `DamageKind`, `BombType`, `PlayerAgent`, `PowerUpReceiver`, `Hostile`, `Collectible`, `GameWorld`, `GameEvent`, `EventBus`, `Events`, `Command`, `InputEvent`, `InputSource`, `View`, `GameSnapshot`, `GameState`, `Rules`, `MapData`, `MapLoader`, `MapValidator`, `MapDesigner`, `Difficulty`, `PlayerFactory`, `EnemyFactory`, `GameSystem`, `NangorBlastException` and its three subclasses. |
| `engine` | Taufiq | `Game` (implements `GameWorld`), `GameLoop`, `Runner`, `GameSession`, `SessionState`, `MenuState` and the screens in `States` (including `ModeMenu`), `MapMaker`, `GameInitializer`, `GameModules`, `Wiring`, `ScoreKeeper`, `GameTimer`, `EndCondition`, `SnapshotBuilder`, `GameConfig`, `EventLogger`. |
| `input` | Taufiq | `KeyBindings`, `Commands` (`Move`, `PlaceBomb`, `SelectBomb`, `Detonate`), `Action`. |
| `view` | Taufiq | `Palette` (glyphs and colors from `DESIGN.md`) and `HudText`, shared by both views. |
| `view.cli` | Taufiq | `CliView`, `CliRenderer`: map, HUD, menu, how-to-play, pause, and end screens. |
| `view.gui` | Taufiq | `GuiLauncher`, `GuiRenderer`, `TilePainter`, `EntityPainter`, `HudPainter`, `Animator`, `Projection`, `ImageCache`, `HeldKeys`. |
| `player` | Arthuro; written by Taufiq | `Player`, `DefaultPlayerFactory` (P-01, P-02). |
| `bomb` | Arthuro; written by Taufiq | `Bomb`, `NormalBomb`, `PumpedBomb`, `RemoteBomb`, `BombFactory` (A-01 to A-03); `Explosion`, `BlastMarker` (A-04); Bomb Kick is `Bomb.kick(Direction)` (B-02). |
| `enemy` | Arion | `Enemy`, `NormalEnemy`, `EnemyBehavior`, `PatrolBehavior`, `DefaultEnemyFactory` (E-01); `ChaseBehavior`, `ChaseState` (E-02); `BossEnemy`, `AttackPhase`, `AttackPattern`, `Mantis`, `Arena`, `AttackMarker` (E-03); `ScytheSwipe`, `JumpSlam` (E-04); `Spiderling`, `Hatchling`, `WallCrawl` (E-05). |
| `world` | Vinandiar; W-01, W-02, W-04, W-05 written by Taufiq | `FloorTile`, `ExitTile`, `Block`, `IndestructibleBlock`, `DestructibleBlock`, `ReinforcedBlock` (W-03); `TextMapLoader`, `TileFactory` (W-01); `MapRulesValidator`, `Reachability` (W-02); `IceTile` (W-04); `PowerUp`, `PowerUpType`, `PowerUpDropSystem` (W-05). |
| `editor` | Vinandiar; written by Taufiq | `MapEditor`, `MapWriter` (B-03). |

A stream imports `nangorblast.core` and its own packages, nothing else. Two streams have two packages, with one import direction each: `player` uses `bomb`, and `editor` uses `world`. Only `engine` wires concrete classes together. This lets four people work without waiting on each other; the one shared dependency is `core`, which was written first and is now frozen.

### Threading model

| Thread name | Job | Shared data |
| --- | --- | --- |
| `input` | Polls the terminal for keys (`Runner`) | Writes `InputEvent`s to a `ConcurrentLinkedQueue` |
| `game-loop` | Fixed-timestep tick (`GameLoop`): handle up to 32 queued keys, then player, enemies and boss, bombs, explosions, power-ups, effects, contacts, end check | Sole writer of game state |
| `render` | Draws the latest snapshot at `render.fps` (`ScheduledExecutorService`) | Reads `AtomicReference<GameSnapshot>` |

- Only `game-loop` mutates the model, so game state needs no locks and cannot deadlock.
- Keys become `Command`s on the `game-loop` thread (`GameSession.dispatch`), so the input thread never touches the model.
- Each tick ends by publishing a new immutable `GameSnapshot`.
- `PAUSED` stops the tick's time advance. Fuses, cooldowns, and the timer all run on tick delta time, so they freeze together.
- At most 32 keys are handled per tick, so an input flood delays keys but never stalls the simulation.
- Chain explosions are resolved with a work queue inside one tick (`Bomb.detonateAll`, A-04). An exploded bomb is inactive and skipped, so the chain has at most one explosion per bomb. All areas are measured before any block breaks.
- `GameSnapshot` holds the top sprite per cell for the CLI, and the ground and the entities with number, direction, and speed for the GUI. The GUI draws on every frame, and `Animator` moves entities smoothly between two snapshots with its own clock, so the model has no animation state.
- Tick rate and render rate come from `config/game.properties` (30 ticks/s, 20 frames/s).
- In the GUI, the JavaFX application thread does the `input` and `render` jobs; `game-loop` is unchanged. `HeldKeys` sends every held movement key on each frame, so two players can move at once (B04). A terminal reports only the last held key, so co-op is best played with `make run-gui`.
- Pending: Asistensi 2 confirms that this model meets the course's concurrency requirement (PRD pending #2).

### Cross-stream interaction

Streams never call each other. They interact in four ways:

1. **Queries and mutations through `GameWorld`** (interface in `core`, implemented by `engine.Game`): `tileAt`, `isWalkable`, `isBlocked(p, mover)`, `entitiesAt`, `entities(kind)`, `players()`, `spawn`, `destroyBlock`, `damageAt(p, source)`, `nearestFreeTile`, `exitPosition`, `nextActivationId`, `random`, `events`.
2. **Events through `EventBus`** (`core.event.Events`): `BombPlaced`, `BombExploded`, `BlockDestroyed`, `EnemyDefeated`, `PlayerDamaged`, `PlayerRespawned`, `PowerUpCollected`, `BossPhaseChanged`, `GameEnded`. `ScoreKeeper` and `EventLogger` subscribe.
3. **Polymorphic hooks on `Entity` and `Tile`:** `Entity.blocks(mover)`, `Entity.onHit(source, world)`, `Tile.onExplosion(source)`, `Tile.onEnter(entity)`, `Tile.afterDestroyed()`.
4. **Role queries** instead of `instanceof`: `Entity.asPlayer()`, `asHostile()`, `asCollectible()` return the entity itself when it plays the role.

The engine owns these rules, so no stream needs to: entities update in `EntityKind` order (F09.3); after the updates, a player sharing a tile with a `Hostile` that `dealsContactDamage()` is hit with an `ENEMY_CONTACT` source, and a `Collectible` on a player's tile is collected (F06.3 #1, #3); inactive entities are removed; then the end check runs (F09.4).

Each stream plugs in through one `core` factory interface, wired in `engine.Wiring`: `MapLoader` and `MapValidator` (world: `TextMapLoader`, `MapRulesValidator`), `PlayerFactory` (player: `DefaultPlayerFactory`), `EnemyFactory` (enemy: `DefaultEnemyFactory`), `MapDesigner` (editor: `MapEditor`), and any number of `GameSystem`s that subscribe to events when a game starts (world: `PowerUpDropSystem`).

Examples: `Explosion` asks each `Tile` how it reacts instead of knowing block classes; `IceTile` returns `MoveEffect.SLIDE` from `Tile.onEnter` instead of touching `Player`; a `PumpedBomb` explosion returns `breaksReinforced() == true` and `bossDamage() == 2` from `DamageSource`.

**Testing a stream alone.** `src/test/java/nangorblast/core/fake/FakeWorld` is a small `GameWorld` built from strings such as `"#..D#"`. Streams test against it, since they may not import `engine`.

### Class diagram

`CLASS-DIAGRAM.md` holds the class diagrams and is the source for every class name in the project documents: a package overview, the `core` contracts, the engine and views, and one diagram per stream. Each owner updates their own diagram when their classes change; the final version goes into the buklet.

### Required concepts

| Concept | Implemented | Planned (task) |
| --- | --- | --- |
| Inheritance | `MenuState` to `MainMenu`, `Paused`, `GameOver`; `NangorBlastException` to `MapLoadException`, `InvalidMapException`, `InvalidConfigException`; `Block` to `IndestructibleBlock`, `DestructibleBlock`, `ReinforcedBlock`; `Entity` to `Enemy` to `NormalEnemy` to `Hatchling`; `Enemy` to `BossEnemy` to `Mantis`; `Bomb` to `NormalBomb`, `PumpedBomb`, `RemoteBomb` | None |
| Abstract class or interface | Abstract: `Entity`, `MenuState`, `Block`, `Enemy`, `BossEnemy`, `Bomb`. Interfaces: `Tile`, `Command`, `View`, `InputSource`, `GameWorld`, `PlayerAgent`, `Hostile`, `Collectible`, `DamageSource`, `SessionState`, `EnemyBehavior`, `AttackPattern`, `MapDesigner`, the factories | None |
| Polymorphism | `Entity.update`, `blocks`, `onHit`, `sprite`; `SessionState.handle` per screen; `Command.execute` per command; `Tile.onExplosion` and `afterDestroyed` per tile and block; `EnemyBehavior.nextMove` per behavior (`PatrolBehavior`, `ChaseBehavior`); `AttackPattern.execute` per attack; `Tile.onEnter` for `IceTile`; `Bomb.bossDamage`, `breaksReinforced`, and `answersDetonator` per bomb | None |
| Generics | `Grid<T>`; `EventBus.subscribe(Class<E>, Listener<? super E>)` with `E extends GameEvent`; `Optional<PlayerAgent>` role queries | None |
| Exceptions | `MapLoadException` (I/O, bad symbol), `InvalidMapException` (fails F00.3), `InvalidConfigException` (bad `config/game.properties`), all under `NangorBlastException`; thrown by `TextMapLoader`, `MapRulesValidator`, `MapEditor`, and `GameConfig` | None |
| Collections | `EnumMap<EntityKind, List<Entity>>` in `Game`; `ConcurrentLinkedQueue<InputEvent>`; `Map<InputEvent, Binding>` in `KeyBindings`; `ArrayDeque` and `HashSet<Position>` BFS in `Game.nearestFreeTile`; `List<Position>` patrol path in `PatrolBehavior`; `ArrayDeque` and `HashMap<Position, Direction>` BFS in `ChaseBehavior.firstStepTo`; `Set<Integer>` in `DefaultEnemyFactory`; `List<AttackPattern>` and `Deque<Position>` in `BossEnemy`; `Set<Long>` in `Enemy` and `Player`; `Deque<Bomb>` in `Bomb.detonateAll`; `EnumMap<BombType, BiFunction>` in `BombFactory`; `Map<Character, Function>` in `TileFactory` | None |
| Concurrency | Named threads `input`, `game-loop`, `render`; `ConcurrentLinkedQueue`, `AtomicReference<GameSnapshot>`, `ScheduledExecutorService`, `CountDownLatch`, `volatile` stop flag (`GameLoop`, `Runner`) | None |

### Design patterns

| Pattern | Use | Implemented | Planned (task) |
| --- | --- | --- | --- |
| MVC | Overall structure; makes CLI and GUI swappable | Model `Game`; controller `GameSession` and `GameLoop`; views `CliView` and `GuiLauncher`, both reading `GameSnapshot` | None |
| State | Screens and `GameState` transitions; boss attack cycle `IDLE`, `WARNING`, `ATTACKING`, `COOLDOWN` | `SessionState`, `MenuState`, `States` (`MainMenu`, `HowToPlay`, `Playing`, `Paused`, `GameOver`), `MapMaker`; `BossEnemy` with `AttackPhase` | None |
| Strategy | Enemy movement and Mantis attacks | `EnemyBehavior` with `PatrolBehavior` and `ChaseBehavior`, held by `NormalEnemy`; `AttackPattern` with `ScytheSwipe`, `JumpSlam`, `Spiderling`, and `WallCrawl`, held by `BossEnemy` | None |
| Factory | Stream factories behind `core` interfaces; tiles from map symbols; bombs from the selected `BombType` | `PlayerFactory`, `EnemyFactory`, `MapLoader` wired in `Wiring`; `DefaultEnemyFactory` builds the five Normal Enemies and Mantis; `DefaultPlayerFactory` builds the players; `TileFactory` and `BombFactory` build tiles and bombs | None |
| Observer | `EventBus` decouples score, logging, and power-up drops from game logic | `EventBus`, `ScoreKeeper`, `EventLogger`, `PowerUpDropSystem` | None |
| Command | Each input becomes a `Command` carrying a player ID; enables remapping and two-player keymaps | `Command`, `Move`, `PlaceBomb`, `SelectBomb`, `Detonate`, `KeyBindings`, executed in `Game.execute` | None |

All six patterns are in the code, and on 1 Dec every class named in the table above exists and has the stated role (B-05 audit). The reasons below are the B-05 write-up for the buklet.

| Pattern | Problem in this game | Why this pattern solves it |
| --- | --- | --- |
| MVC | The spec requires a terminal game and the group builds a JavaFX view (B01) on the same rules. | `Game` knows nothing about Lanterna or JavaFX. Both views draw the same immutable `GameSnapshot`, so the GUI was added without touching a game rule, and `CliRendererTest` and `GuiRendererTest` check each view on its own. |
| State | The program switches between the menu, How to Play, playing, pause, and game over (F09.1, F09.2, F09.5), and each screen reads keys differently. | Each screen is one `SessionState`; `GameSession` forwards every key and tick to the current state. A pause key in `Playing` and a `1` in `MainMenu` never meet in one `if` chain, and adding a screen is one new class. The boss cycle (`AttackPhase`) uses the same idea for warning, attack, and cooldown. |
| Strategy | Normal Enemies patrol or chase (F05.2) and Mantis has four attacks with phase changes (F05.3.5). | `NormalEnemy` holds an `EnemyBehavior` and `BossEnemy` holds a list of `AttackPattern`s, so a behavior or an attack is a class that can be tested alone and swapped without editing the enemy. |
| Factory | `engine` must create players, enemies, tiles, and bombs that live in other streams' packages, but streams may import only `core`. | `engine` asks `PlayerFactory`, `EnemyFactory`, and `MapLoader` (wired once in `Wiring`) for objects; `TileFactory` maps a map symbol to a `Tile`, and `BombFactory` maps a `BombType` to a `Bomb`. Replacing an implementation is one line in `Wiring`. |
| Observer | Score (F08), the event log, and power-up drops (F06.3 #7) react to things that happen in other streams: an enemy dies, a block breaks. | Streams publish `GameEvent`s on the `EventBus`; `ScoreKeeper`, `EventLogger`, and `PowerUpDropSystem` subscribe. The bomb code never calls the score code, so neither depends on the other. |
| Command | Keys must be remappable from `config/game.properties`, two players need separate keymaps (B04), and only the `game-loop` thread may change the game. | `KeyBindings` turns a key into a `Command` (`Move`, `PlaceBomb`, `SelectBomb`, `Detonate`) carrying a player ID; the `game-loop` thread executes it on that player. Input code never touches game state, which is what makes the threading model lock-free. |

### SOLID

| Principle | Application |
| --- | --- |
| Single Responsibility | One package per concern; `TextMapLoader`, `MapRulesValidator`, and `CliRenderer` are separate classes |
| Open/Closed | A new tile, attack, bomb, or view is a new class; `engine` is not edited |
| Liskov Substitution | Any `Bomb`, `Tile`, or `Enemy` subtype works wherever the base type is used; `Hatchling` is a valid `NormalEnemy` |
| Interface Segregation | Streams receive the narrow `GameWorld` view they need, not the whole `Game` |
| Dependency Inversion | Streams depend on `core` interfaces; the mode reaches the streams as a `core.Difficulty` given to `DefaultEnemyFactory` and `DefaultPlayerFactory`, never as a global setting; `engine` injects implementations through `Wiring` |

## Implementation Plan

Points are rough effort estimates (1 point is about half a day). Phase dates and first-PR dates are in `WORKFLOW.md`. Every stream task depends only on C-02 and on earlier tasks of the same owner.

### Engine & Integration: Taufiq

| ID | Step | Pts | Depends on | Completion criteria |
| --- | --- | --- | --- | --- |
| C-01 | Gradle scaffold, wrapper, `Makefile`, folders `src/ config/ doc/` | 1 | None | `make build`, `make run`, `make test`, `make clean` work on a clean clone. |
| C-02 | `core` contracts plus a runnable skeleton with stub streams | 3 | C-01 | All types in the `core` row above compile; the skeleton starts and draws the map; each stream has a fake to test against. |
| C-03 | Game loop and threads | 3 | C-02 | Named threads run; commands drain in order; a snapshot is published every tick; a 60 s soak test shows no deadlock. |
| C-04 | Game state machine, initialization, restart | 2 | C-03 | F00.2 steps run in order; restart restores every initial value (F00.4); all five states are reachable. |
| C-05 | Score, timer, win/lose check | 1 | C-04 | F08 table values are awarded; the bonus applies only on `WIN`; timer 0 gives `LOSE`. |
| C-06 | CLI renderer and HUD | 2 | C-02 | The map renders with the `DESIGN.md` glyphs; lives, score, timer, and selected bomb are shown; no flicker. |
| C-07 | Input mapping; menu, how-to-play, pause, and end screens | 2 | C-04 | Menu rules F09.1.2 pass; pause freezes all timers; resume, restart, and back-to-menu work. |
| C-08 | Distinct bomb sprites (F02.3 #10) | 1 | C-06 | `SpriteId` has one value per `BombType` in place of `BOMB`; `Palette`, `DESIGN.md`, and `CLASS-DIAGRAM.md` give each its own glyph; `CliRendererTest` shows three different glyphs. This is a `core` change made by the lead. |
| B-01 | JavaFX view | 5 | C-02 | The full game is playable in a window from the same `GameSnapshot`; the CLI still works. |
| BX-01 | Difficulty modes (BXX creativity bonus) | 2 | I-02 | Creative, Easy, Medium, and Hard as in US-BXX; Hard is the default and unchanged; every mode rule has a test. |
| B-05 | Pattern audit: five patterns documented with code locations | 1 | I-02 | The design-pattern table above matches the code; the text is ready for the buklet. |

### Player & Arsenal: Arthuro

| ID | Step | Pts | Depends on | Completion criteria |
| --- | --- | --- | --- | --- |
| P-01 | `Player` and `DefaultPlayerFactory`: movement, collision | 2 | C-02 | Moves at its speed; blocked by blocks, enemies, active bombs, and edges; applies a tile's `MoveEffect`. |
| P-02 | `Player` lives, damage, invulnerability, respawn | 2 | P-01 | One life per activation; 1.5 s invulnerability; nearest-free-tile respawn; power-up effects kept. |
| A-01 | `Bomb`, `NormalBomb`, `BombFactory`: placement and capacity | 2 | C-02 | 3 s fuse; capacity decreases on placement and returns after the explosion; no re-entry onto an active bomb; a placed bomb never moves (F02.3 #6). |
| A-02 | `PumpedBomb` and bomb selection | 1 | A-01 | 4.5 s fuse; range +2 capped at 7; selection persists until changed and never changes placed bombs (F02.3 #2, #4). |
| A-03 | `RemoteBomb` and detonate | 1 | A-01 | Usable only when unlocked; no fuse; detonate triggers all of the owner's remote bombs. |
| A-04 | `Explosion`: propagation, damage, chain reaction | 3 | A-01 | All 14 rules of F03.2 pass unit tests; one explosion per activation (F02.3 #8); a chain across every bomb on the map resolves in one tick. |
| B-02 | Bomb Kick (`Bomb.kick`) | 2 | A-04 | The bomb slides until blocked; its fuse keeps running; it still explodes correctly. |
| B-04 | Local multiplayer (co-op) | 2 | P-02 | Two `Player`s with separate keymaps, lives, and power-ups; shared score and timer; win/lose per B04. |

### Enemies: Arion

| ID | Step | Pts | Depends on | Completion criteria |
| --- | --- | --- | --- | --- |
| E-01 | `Enemy`, `NormalEnemy`, `PatrolBehavior`, `DefaultEnemyFactory` | 2 | C-02 | Follows a defined path; dies to any explosion; contact damages the player. |
| E-02 | `ChaseBehavior` and `ChaseState` | 2 | E-01 | `PATROL` and `CHASE` switch at 3 tiles; returns to its path after losing the player. |
| E-03 | `BossEnemy`, `AttackPhase`, `AttackPattern`, `Mantis` | 3 | E-01 | Warning 1 s, then attack, then cooldown 5 s; vulnerable for the first 4 s after flagged attacks; phase 2 at half health; no immediate repeat; attacks stop at blocks. |
| E-04 | `ScytheSwipe` and `JumpSlam` | 2 | E-03 | Areas and durations match F05.3.5 in both phases. |
| E-05 | `Spiderling` (spawns `Hatchling`) and `WallCrawl` | 2 | E-03 | 3 Hatchlings (4 in phase 2) spawn on free tiles and chase; Wall Crawl repositions, then swipes in phase 2. |

### World & Editor: Vinandiar

| ID | Step | Pts | Depends on | Completion criteria |
| --- | --- | --- | --- | --- |
| W-01 | `TextMapLoader` and `TileFactory`: map file format, spawn data | 2 | C-02 | `config/white-glacier.map` loads to the exact spec layout; an unknown symbol throws `MapLoadException`. |
| W-02 | `MapRulesValidator` | 3 | W-01 | Each F00.3 rule has a failing test map; boss area and exit reachability are checked; an invalid map yields an error and no game. |
| W-03 | `FloorTile`, `ExitTile`, `Block` and its three subclasses | 2 | C-02 | The three block types follow F04; a destroyed block becomes walkable. |
| W-04 | `IceTile` sliding | 2 | W-03 | The slide continues to the first normal tile or stops before an obstacle; no direction change mid-slide; bombs are unaffected. |
| W-05 | `PowerUp`, `PowerUpType`, `PowerUpDropSystem` | 2 | W-03 | Five effects with caps; 30% drop; a guaranteed Remote Detonator; only players can pick up. |
| B-03 | `MapEditor` and `MapWriter`: Map Maker with save and load | 4 | W-02 | Create or edit a map, validate it, save it, load it, and play it. |

### Integration and deliverables

| ID | Step | Owner | Depends on | Completion criteria |
| --- | --- | --- | --- | --- |
| M-01 | Schedule Asistensi 1 with the assistant | Taufiq | None | Time agreed at least 24 h ahead. |
| M-02 | Asistensi 1 | All | M-01 | Held by 16 Nov; every attendee submits the form within 1 h. |
| M-03 | Invite the assistant to the repository | Taufiq | None | Invitation accepted. |
| M-04 | Class-diagram PDF | All, merged by Taufiq | C-02 | `CLASS-DIAGRAM.md` exported to PDF and submitted. |
| M-05 | Task-division PDF | Taufiq | None | `TASK-DIVISION.md` exported to PDF and submitted. |
| M-06 | Submit Milestone 1 | Taufiq | M-03, M-04, M-05 | Form submitted by 17 Nov 20.10. |
| I-01 | Integration checkpoint 1 (MVP) | Taufiq and all | C-03 to C-07, P-01, P-02, A-01, A-04, E-01, W-01, W-03 | One build on `main` with the real streams is playable from menu to `WIN` or `LOSE`. |
| I-02 | Integration checkpoint 2 (feature freeze) | Taufiq and all | all Must tasks | Every PRD acceptance criterion for US-01 to US-09 passes. |
| M-07 | Asistensi 2 | All | I-02 | Held by 3 Dec; open PRD questions asked; forms submitted within 1 h. |
| I-03 | Final integration test | All | I-02, all bonuses | Full manual test script passes with bonuses on; no known crash. |
| M-08 | Buklet (A5, at most 15 pages, PDF) | All; editor pending | I-02 | Contains every item in the spec's Buklet section; PDF saved in `doc/`. |
| M-09 | Log activity | All, merged by Taufiq | None | One document with a table per member in the spec format; PDF saved in `doc/`. |
| M-10 | Release `v1.0.0` and submit Milestone 2 | Taufiq | I-03, M-08, M-09 | Release holds source, buklet, and log; repository public; form submitted before 4 Dec 20.10. |
