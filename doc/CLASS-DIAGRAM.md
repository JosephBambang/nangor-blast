# Class Diagram: Nangor Blast

IF2010 Object-Oriented Programming 2026 · Map Type D, White Glacier · Milestone 1 · Last updated 1 Dec 2026

Structure of the objects in the game. Root package `nangorblast`; source in `src/main/java/nangorblast/`.

- Every diagram is implemented and drawn from the code. Diagrams 4 and 6 were completed on 1 Dec.
- `core` gained `MapDesigner` and `GameSnapshot.Screen.MAP_EDITOR` on 1 Dec for the Map Maker (B-03); no existing contract changed. On 3 Dec, for the BXX difficulty modes: the `Difficulty` enum and `GameSnapshot.difficulty`. Also on 1 Dec, for the GUI: `Entity.direction()` and `Entity.speed()` with default values, and `tiles` and `entities` in `GameSnapshot`.

## Legend

| Notation | Meaning |
| --- | --- |
| `A <\|-- B` | B extends A (inheritance) |
| `A <\|.. B` | B implements interface A |
| `A o-- B` | A holds B (aggregation); numbers are multiplicities |
| `A --> B` | A uses B |
| `A ..> B` | A creates or depends on B |
| `<<interface>>`, `<<abstract>>`, `<<enumeration>>`, `<<record>>` | Kind of type |
| `+` public, `#` protected, `-` private | Visibility |

## 1. Overview: packages and MVC

Each stream depends only on `core`. Only `engine` knows the concrete classes and wires them together (`engine.Wiring`).

```mermaid
flowchart TB
    subgraph View["View"]
        cli["view.cli<br/>Lanterna terminal"]
        gui["view.gui<br/>JavaFX window"]
    end
    subgraph Controller["Controller"]
        input["input<br/>keys → Command"]
        engine["engine<br/>loop · states · rules wiring"]
    end
    subgraph Model["Model"]
        core["core<br/>shared contracts"]
        player["player + bomb<br/>Arthuro"]
        enemy["enemy<br/>Arion"]
        world["world + editor<br/>Vinandiar"]
    end

    cli -- "reads GameSnapshot" --> core
    gui -- "reads GameSnapshot" --> core
    input --> core
    engine --> core
    engine -. "wires" .-> player
    engine -. "wires" .-> enemy
    engine -. "wires" .-> world
    player --> core
    enemy --> core
    world --> core
```

## 2. Core contracts (implemented)

### 2a. Entities, tiles, and the world

```mermaid
classDiagram
    direction TB

    class Entity {
        <<abstract>>
        #Position position
        #boolean active
        +position() Position
        +isActive() boolean
        +deactivate()
        +direction() Direction
        +speed() double
        +kind()* EntityKind
        +sprite()* SpriteId
        +update(double dt, GameWorld world)*
        +blocks(Entity mover) boolean
        +onHit(DamageSource source, GameWorld world)
        +asPlayer() Optional~PlayerAgent~
        +asHostile() Optional~Hostile~
        +asCollectible() Optional~Collectible~
    }

    class PowerUpReceiver {
        <<interface>>
        +increaseBombCapacity()
        +increaseBlastRange()
        +increaseSpeed()
        +unlockRemote()
        +addLife()
    }

    class PlayerAgent {
        <<interface>>
        +playerId() int
        +direction() Direction
        +lives() int
        +isInvulnerable() boolean
        +bombCapacity() int
        +activeBombs() int
        +blastRange() int
        +speed() double
        +isRemoteUnlocked() boolean
        +selectedBomb() BombType
        +requestMove(Direction, GameWorld)
        +placeBomb(GameWorld)
        +selectBomb(BombType)
        +detonateRemote(GameWorld)
    }

    class Hostile {
        <<interface>>
        +isBoss() boolean
        +health() int
        +maxHealth() int
        +scoreValue() int
        +phase() int
        +isVulnerable() boolean
        +requiredForWin() boolean
        +dealsContactDamage() boolean
    }

    class Collectible {
        <<interface>>
        +collect(PlayerAgent, GameWorld)
    }

    class DamageSource {
        <<interface>>
        +kind() DamageKind
        +activationId() long
        +bossDamage() int
        +breaksReinforced() boolean
        +ownerId() int
    }

    class Tile {
        <<interface>>
        +isWalkable() boolean
        +onExplosion(DamageSource) TileReaction
        +onEnter(Entity) MoveEffect
        +sprite() SpriteId
        +afterDestroyed() Tile
    }

    class GameWorld {
        <<interface>>
        +width() int
        +height() int
        +inBounds(Position) boolean
        +tileAt(Position) Tile
        +isWalkable(Position) boolean
        +isBlocked(Position, Entity) boolean
        +entitiesAt(Position) List~Entity~
        +entities(EntityKind) List~Entity~
        +players() List~PlayerAgent~
        +spawn(Entity)
        +destroyBlock(Position)
        +damageAt(Position, DamageSource)
        +nearestFreeTile(Position, Entity) Optional~Position~
        +exitPosition() Position
        +nextActivationId() long
        +random() Random
        +events() EventBus
    }

    class Grid~T~ {
        -int width
        -int height
        -List~T~ cells
        +of(int, int, Function)$ Grid~T~
        +get(Position) T
        +set(Position, T)
        +inBounds(Position) boolean
        +neighbors(Position) List~Position~
        +positions() List~Position~
        +copy() Grid~T~
    }

    class Position {
        <<record>>
        +int x
        +int y
        +translate(Direction) Position
        +translate(Direction, int) Position
        +manhattan(Position) int
        +chebyshev(Position) int
    }

    class MapData {
        <<record>>
        +String name
        +Grid~Tile~ tiles
        +Position playerSpawn
        +List~Position~ enemySpawns
        +Position bossSpawn
        +Position exit
        +List~Entity~ items
    }

    PowerUpReceiver <|-- PlayerAgent
    Entity ..> GameWorld : update(dt, world)
    Entity ..> DamageSource : onHit
    Tile ..> DamageSource : onExplosion
    GameWorld o-- "1" Grid
    MapData o-- "1" Grid : tiles
    MapData o-- "5" Position : enemySpawns
    Grid o-- "140" Tile : 14 x 10
```

### 2b. Stream plug-in points, events, input, and views

```mermaid
classDiagram
    direction LR

    class MapLoader {
        <<interface>>
        +load(Path) MapData
    }
    class MapValidator {
        <<interface>>
        +validate(MapData)
    }
    class PlayerFactory {
        <<interface>>
        +createPlayer(int playerId, Position spawn) PlayerAgent
    }
    class EnemyFactory {
        <<interface>>
        +createNormalEnemy(int index, Position spawn, MapData) Entity
        +createBoss(Position spawn, MapData) Entity
    }
    class GameSystem {
        <<interface>>
        +install(GameWorld)
    }

    class MapDesigner {
        <<interface>>
        +brushes() List~Brush~
        +width() int
        +height() int
        +spriteAt(Position) SpriteId
        +place(Position, char)
        +clear()
        +validate() List~String~
        +load(Path)
        +save(Path)
    }

    class EventBus {
        -List~Subscription~ subscriptions
        +subscribe(Class~E~, Listener~E~)
        +publish(GameEvent)
        +clear()
    }
    class Listener~E~ {
        <<interface>>
        +on(E event)
    }
    class GameEvent {
        <<interface>>
    }
    class Events {
        BombPlaced
        BombExploded
        BlockDestroyed
        EnemyDefeated
        PlayerDamaged
        PlayerRespawned
        PowerUpCollected
        BossPhaseChanged
        GameEnded
    }
    EventBus o-- "*" Listener
    EventBus ..> GameEvent : delivers
    GameEvent <|.. Events : 9 records

    class Command {
        <<interface>>
        +playerId() int
        +execute(PlayerAgent, GameWorld)
    }
    class InputEvent {
        <<record>>
        +Key key
        +char character
    }
    class InputSource {
        <<interface>>
        +poll() Optional~InputEvent~
    }
    class View {
        <<interface>>
        +render(GameSnapshot)
        +close()
    }
    class GameSnapshot {
        <<record>>
        +long sequence
        +GameState state
        +Screen screen
        +List~SpriteId~ cells
        +List~SpriteId~ tiles
        +List~EntityView~ entities
        +List~PlayerHud~ players
        +Optional~BossHud~ boss
        +int score
        +int timeLeft
        +String message
    }
    InputSource ..> InputEvent
    View ..> GameSnapshot
```

### 2c. Enumerations and exceptions

```mermaid
classDiagram
    direction LR

    class Direction {
        <<enumeration>>
        UP
        DOWN
        LEFT
        RIGHT
        +opposite() Direction
    }
    class Difficulty {
        <<enumeration>>
        CREATIVE
        EASY
        MEDIUM
        HARD
        +label() String
        +enemySpeedShare() double
        +scaledHealth(int) int
        +invulnerable() boolean
        +timed() boolean
    }
    class BombType {
        <<enumeration>>
        NORMAL
        PUMPED
        REMOTE
    }
    class GameState {
        <<enumeration>>
        MENU
        PLAYING
        PAUSED
        WIN
        LOSE
        +isOver() boolean
    }
    class EntityKind {
        <<enumeration>>
        PLAYER
        ENEMY
        BOSS
        BOMB
        EXPLOSION
        POWER_UP
    }
    class DamageKind {
        <<enumeration>>
        EXPLOSION
        BOSS_ATTACK
        ENEMY_CONTACT
        HAZARD
    }
    class TileReaction {
        <<enumeration>>
        CONTINUE
        STOP
        DESTROY
    }
    class MoveEffect {
        <<enumeration>>
        NONE
        SLIDE
    }

    class Exception
    class NangorBlastException
    class MapLoadException
    class InvalidMapException
    class InvalidConfigException
    Exception <|-- NangorBlastException
    NangorBlastException <|-- MapLoadException
    NangorBlastException <|-- InvalidMapException
    NangorBlastException <|-- InvalidConfigException
```

`SpriteId` (23 values, one per drawable object, including one per bomb type for F02.3 #10) is also in `core`; its glyphs and colors are in `DESIGN.md`.

## 3. Engine, input, and views: Taufiq (implemented)

```mermaid
classDiagram
    direction TB

    class Game {
        -MapData currentMap
        -Grid~Tile~ tiles
        -List~PlayerAgent~ players
        -Map~EntityKind, List~Entity~~ entities
        -EventBus events
        -ScoreKeeper score
        -GameTimer timer
        -GameState gameState
        +player() PlayerAgent
        +enemies() List~Entity~
        +bombs() List~Entity~
        +explosions() List~Entity~
        +blocks() Grid~Tile~
        +powerUps() List~Entity~
        +score() int
        +timer() int
        +gameState() GameState
    }
    class GameWorld {
        <<interface>>
    }
    GameWorld <|.. Game

    class GameLoop {
        -GameSession session
        -Queue~InputEvent~ inputs
        -AtomicReference~GameSnapshot~ latest
        -CountDownLatch finished
        -boolean stopRequested
        +submit(InputEvent)
        +latestSnapshot() GameSnapshot
        +start()
        +stop()
    }
    class GameSession {
        -SessionState state
        -Game game
        -KeyBindings bindings
        +handle(InputEvent)
        +tick(double dt)
        +snapshot() GameSnapshot
    }
    class SessionState {
        <<interface>>
        +gameState() GameState
        +screen() Screen
        +handle(GameSession, InputEvent)
        +tick(GameSession, double)
        +mapView(GameSession) MapView
    }
    class MenuState {
        <<abstract>>
        -List~String~ options
        +choose(GameSession, int)*
    }
    class MainMenu
    class HowToPlay
    class Playing
    class Paused
    class GameOver {
        -GameState result
    }
    SessionState <|.. MenuState
    SessionState <|.. HowToPlay
    class ModeMenu {
        -Path map
        -SessionState back
    }
    MenuState <|-- ModeMenu
    class MapMaker {
        -MapDesigner designer
        -Path folder
        -Position cursor
        -int brush
        -int slot
    }
    SessionState <|.. MapMaker
    SessionState <|.. Playing
    MenuState <|-- MainMenu
    MenuState <|-- Paused
    MenuState <|-- GameOver

    class GameInitializer {
        -GameModules modules
        +newGame(Path) Game
    }
    class GameModules {
        <<record>>
        +MapLoader mapLoader
        +MapValidator mapValidator
        +Function~Difficulty, PlayerFactory~ playerFactory
        +Function~Difficulty, EnemyFactory~ enemyFactory
        +List~GameSystem~ systems
        +MapDesigner mapDesigner
    }
    class Wiring {
        +defaultModules()$ GameModules
    }
    class ScoreKeeper {
        -int score
        +applyWinBonus(int lives, int seconds)
    }
    class GameTimer {
        -double remaining
        +advance(double dt)
        +isExpired() boolean
    }
    class EndCondition {
        +evaluate(Game)$ Optional~GameState~
    }
    class SnapshotBuilder {
        +mapView(Game)$ MapView
    }
    class EventLogger
    class GameSystem {
        <<interface>>
    }
    GameSystem <|.. EventLogger

    class KeyBindings {
        -Map~InputEvent, Binding~ byKey
        +toCommand(InputEvent, int playerId) Optional~Command~
        +isPause(InputEvent) boolean
    }
    class Command {
        <<interface>>
    }
    class Move {
        <<record>>
        +int playerId
        +Direction direction
    }
    class PlaceBomb {
        <<record>>
    }
    class SelectBomb {
        <<record>>
        +BombType type
    }
    class Detonate {
        <<record>>
    }
    Command <|.. Move
    Command <|.. PlaceBomb
    Command <|.. SelectBomb
    Command <|.. Detonate
    KeyBindings ..> Command : creates

    class Runner {
        +run(GameLoop, InputSource, View, int fps)$
    }
    class View {
        <<interface>>
    }
    class InputSource {
        <<interface>>
    }
    class CliView {
        -Terminal terminal
        -CliRenderer renderer
    }
    class CliRenderer {
        +draw(TextGraphics, TerminalSize, GameSnapshot)
    }
    class GuiLauncher {
        +launch(GameLoop, GameConfig)$
    }
    class GuiRenderer {
        +draw(GraphicsContext, GameSnapshot, double now)
    }
    class TilePainter {
        +ground(GraphicsContext, SpriteId, int col, int row, double clock)
        +blockShadow(GraphicsContext, int col, int row, boolean rightEdge)
        +block(GraphicsContext, SpriteId, int col, int row)
    }
    class EntityPainter {
        +paintGround(GraphicsContext, SpriteId, double x, double y, Pose)
        +paint(GraphicsContext, SpriteId, double x, double y, Pose)
    }
    class HudPainter {
        +paint(GraphicsContext, GameSnapshot)
    }
    class Animator {
        +double MAX_GLIDE = 0.25$
        -Map~Long, Track~ tracks
        -double clock
        +update(GameSnapshot, double now)
        +x(EntityView) double
        +y(EntityView) double
        +height(EntityView) double
    }
    class Projection {
        +double TILE = 48$
        +double DEPTH = 44$
        +double BLOCK = 18$
        +x(double col)$ double
        +y(double row)$ double
        +depthRow(double row)$ int
    }
    class ImageCache {
        -Map~Key, Image~ images
        +draw(GraphicsContext, String, int, double, double, double, double, Consumer)
    }
    TilePainter o-- "1" ImageCache
    TilePainter ..> Projection
    GuiRenderer ..> Projection
    GuiRenderer o-- "1" TilePainter
    GuiRenderer o-- "1" EntityPainter
    GuiRenderer o-- "1" HudPainter
    GuiRenderer o-- "1" Animator
    class HeldKeys {
        -Map~KeyCode, InputEvent~ down
        +movement() Collection~InputEvent~
    }
    class Palette {
        +style(SpriteId)$ Style
    }
    View <|.. CliView
    InputSource <|.. CliView
    CliView o-- "1" CliRenderer
    GuiLauncher o-- "1" GuiRenderer
    GuiLauncher o-- "1" HeldKeys
    CliRenderer ..> Palette
    GuiRenderer ..> Palette

    GameLoop o-- "1" GameSession
    GameSession o-- "1" SessionState
    GameSession o-- "0..1" Game
    GameSession --> KeyBindings
    GameSession --> GameInitializer
    GameInitializer o-- "1" GameModules
    Wiring ..> GameModules : builds
    GameInitializer ..> Game : builds
    Game o-- "1" ScoreKeeper
    Game o-- "1" GameTimer
    Game ..> EndCondition
    GameSession ..> SnapshotBuilder
    Runner --> GameLoop
    Runner --> View
    Runner --> InputSource
    GuiLauncher --> GameLoop
```

The placeholders of `engine.stub` were deleted on 1 Dec, when `Wiring` switched to the real streams. `StubEnemy` remains in the test sources for `GameTest` and `CoopTest`.

## 4. Player & Arsenal (implemented by Taufiq, stream of Arthuro)

```mermaid
classDiagram
    direction TB

    class Entity {
        <<abstract>>
    }
    class PlayerAgent {
        <<interface>>
    }
    class DamageSource {
        <<interface>>
    }
    class PlayerFactory {
        <<interface>>
    }

    class Player {
        +double BASE_SPEED = 4.0$
        -int playerId
        -Position spawn
        -Direction direction
        -int lives
        -int bombCapacity
        -int blastRange
        -double speed
        -boolean remoteUnlocked
        -BombType selectedBomb
        -double invulnerableTimer
        -double moveCooldown
        -boolean sliding
        -List~Bomb~ bombs
        -Set~Long~ damagedBy
        +requestMove(Direction, GameWorld)
        +placeBomb(GameWorld)
        +selectBomb(BombType)
        +detonateRemote(GameWorld)
        +activeBombs() int
        +onHit(DamageSource, GameWorld)
        -slide(GameWorld)
        -respawn(GameWorld)
    }
    class DefaultPlayerFactory {
        -BombFactory bombs
        -Difficulty difficulty
        +createPlayer(int, Position) PlayerAgent
    }
    Entity <|-- Player
    PlayerAgent <|.. Player
    PlayerFactory <|.. DefaultPlayerFactory
    DefaultPlayerFactory ..> Player : creates
    Player --> BombFactory

    class Bomb {
        <<abstract>>
        +double KICK_SPEED = 8.0$
        #BombType type
        #PlayerAgent owner
        #double fuseTime
        #int blastRange
        -Explosion explosion
        -Direction rolling
        +detonate(GameWorld)
        +detonateAll(Collection~Bomb~, GameWorld)$
        +at(Position, GameWorld)$ Optional~Bomb~
        +kick(Direction)
        +isFinished() boolean
        +answersDetonator() boolean
        #bossDamage()* int
        #breaksReinforced()* boolean
    }
    class NormalBomb {
        +double FUSE_SECONDS = 3.0$
    }
    class PumpedBomb {
        +double FUSE_SECONDS = 4.5$
        +int EXTRA_RANGE = 2$
        +int MAX_RANGE = 7$
        +int BOSS_DAMAGE = 2$
    }
    class RemoteBomb {
        no fuse
        +answersDetonator() boolean
    }
    class BombFactory {
        -Map~BombType, BiFunction~ makers
        +create(BombType, PlayerAgent, Position) Bomb
    }
    class Explosion {
        +double DURATION_SECONDS = 0.5$
        -int blastRange
        -double duration
        -PlayerAgent owner
        -DamageSource source
        -Set~Position~ area
        -List~Position~ brokenBlocks
        ~spread(GameWorld)
        ~destroyBlocks(GameWorld)
        ~damage(GameWorld)
    }
    class BlastMarker

    Entity <|-- Bomb
    Bomb <|-- NormalBomb
    Bomb <|-- PumpedBomb
    Bomb <|-- RemoteBomb
    BombFactory ..> Bomb : creates
    Entity <|-- Explosion
    Entity <|-- BlastMarker
    Explosion o-- "1" DamageSource
    Explosion o-- "1..*" BlastMarker : one per tile
    Bomb ..> Explosion : produces 1
    Player "1" o-- "0..3" Bomb : active bombs
```

- `Explosion` holds a `DamageSource` because `Entity.kind()` and `DamageSource.kind()` have different return types, so one class cannot have both.
- Bomb Kick (B02) is `Bomb.kick(Direction)`: a kicked bomb moves each tick until blocked while its fuse keeps running.
- Co-op (B04) uses `Player` with `playerId` 2 and the second keymap in `KeyBindings`; `Game` holds `List<PlayerAgent>`.

## 5. Enemies: Arion (implemented)

```mermaid
classDiagram
    direction TB

    class Entity {
        <<abstract>>
    }
    class Hostile {
        <<interface>>
    }
    class EnemyFactory {
        <<interface>>
    }

    class Enemy {
        <<abstract>>
        #int health
        #int maxHealth
        #double speed
        #int scoreValue
        #Direction direction
        -double moveCooldown
        -Set~Long~ damagedBy
        #tickCooldown(double dt)
        #canStep() boolean
        #tryStep(Direction, GameWorld) boolean
        #damageFrom(DamageSource) int
        +onHit(DamageSource, GameWorld)
        +blocks(Entity) boolean
    }
    class NormalEnemy {
        +double BASE_SPEED = 2.0$
        -EnemyBehavior behavior
        +update(double dt, GameWorld)
        +setBehavior(EnemyBehavior)
    }
    class Hatchling {
        +int SCORE_VALUE = 0$
        +requiredForWin() boolean
    }
    class EnemyBehavior {
        <<interface>>
        +nextMove(Enemy, GameWorld) Optional~Direction~
    }
    class PatrolBehavior {
        -List~Position~ path
        -int index
        -int step
        +alongLongestLine(Position, Grid~Tile~)$ PatrolBehavior
        +path() List~Position~
    }
    class ChaseBehavior {
        +int DETECTION_RANGE = 3$
        +int UNLIMITED_RANGE$
        -int detectionRange
        -ChaseState state
        -PatrolBehavior patrol
        ~firstStepTo(Enemy, GameWorld, Predicate~Position~)$ Optional~Direction~
        +state() ChaseState
    }
    class ChaseState {
        <<enumeration>>
        PATROL
        CHASE
    }

    class BossEnemy {
        <<abstract>>
        #int currentPhase
        #AttackPattern attackPattern
        #double attackCooldown
        #boolean vulnerable
        #AttackPhase attackPhase
        #List~Position~ targetTiles
        #List~AttackPattern~ attacks
        #Arena arena
        -Deque~Position~ movePath
        #chooseAttack(GameWorld) AttackPattern
        +moveTo(Position)
        +moveAlong(List~Position~, double seconds)
        +setContactDamage(boolean)
        +nearestPlayer(GameWorld) Optional~PlayerAgent~
    }
    class AttackPhase {
        <<enumeration>>
        IDLE
        WARNING
        ATTACKING
        COOLDOWN
    }
    class Mantis {
        +int MAX_HEALTH = 8$
    }
    class AttackPattern {
        <<interface>>
        +canUse(BossEnemy, GameWorld) boolean
        +aim(BossEnemy, GameWorld)
        +targetTiles(BossEnemy, GameWorld) List~Position~
        +duration(int phase) double
        +makesVulnerable() boolean
        +execute(BossEnemy, GameWorld)
        +followUp(BossEnemy, GameWorld) Optional~AttackPattern~
    }
    class ScytheSwipe {
        +int DEPTH = 1$
        +int DEPTH_PHASE_TWO = 2$
    }
    class JumpSlam {
        +int RADIUS = 1$
        +int RADIUS_PHASE_TWO = 2$
        -Position target
    }
    class Spiderling {
        +int SUMMONS = 3$
        +int SUMMONS_PHASE_TWO = 4$
        +int MAX_ALIVE = 4$
        -List~Hatchling~ summoned
    }
    class WallCrawl {
        +int MIN_DISTANCE = 3$
        -ScytheSwipe followUp
        -List~Position~ path
    }
    class Arena {
        <<record>>
        +int minX
        +int minY
        +int maxX
        +int maxY
        +around(Position, int, int, int)$ Arena
        +contains(Position) boolean
    }
    class AttackMarker {
        -SpriteId sprite
    }
    class DefaultEnemyFactory {
        +Set~Integer~ CHASE_INDICES$
        +Arena WHITE_GLACIER_ARENA$
        -Difficulty difficulty
        +createNormalEnemy(int, Position, MapData) Entity
        +createBoss(Position, MapData) Entity
    }

    Entity <|-- Enemy
    Hostile <|.. Enemy
    Enemy <|-- NormalEnemy
    NormalEnemy <|-- Hatchling
    Enemy <|-- BossEnemy
    BossEnemy <|-- Mantis
    NormalEnemy o-- "1" EnemyBehavior
    EnemyBehavior <|.. PatrolBehavior
    EnemyBehavior <|.. ChaseBehavior
    ChaseBehavior o-- "1" PatrolBehavior
    ChaseBehavior --> ChaseState
    BossEnemy --> AttackPhase
    BossEnemy o-- "4" AttackPattern
    AttackPattern <|.. ScytheSwipe
    AttackPattern <|.. JumpSlam
    AttackPattern <|.. Spiderling
    AttackPattern <|.. WallCrawl
    Spiderling o-- "0..*" Hatchling : summons
    WallCrawl --> ScytheSwipe : phase 2 follow-up
    BossEnemy o-- "1" Arena
    Entity <|-- AttackMarker
    BossEnemy o-- "0..*" AttackMarker
    EnemyFactory <|.. DefaultEnemyFactory
    DefaultEnemyFactory ..> NormalEnemy : creates 5, 3 patrol and 2 chase
    DefaultEnemyFactory ..> Mantis : creates 1
```

The boss cycle is `IDLE → WARNING (1 s) → ATTACKING (attack duration) → COOLDOWN (5 s, vulnerable for the first 4 s after Scythe Swipe or Jump Slam)`.

## 6. World & Editor: Vinandiar (implemented; W-01, W-02, W-04, W-05, B-03 and ReinforcedBlock by Taufiq)

```mermaid
classDiagram
    direction TB

    class Tile {
        <<interface>>
    }
    class MapLoader {
        <<interface>>
    }
    class MapValidator {
        <<interface>>
    }
    class GameSystem {
        <<interface>>
    }
    class Entity {
        <<abstract>>
    }
    class Collectible {
        <<interface>>
    }

    class FloorTile {
        onExplosion returns CONTINUE
    }
    class IceTile {
        onEnter returns SLIDE
    }
    class ExitTile {
        onExplosion returns CONTINUE
    }
    class Block {
        <<abstract>>
        -Position position
        -boolean active
        +position() Position
        +isActive() boolean
        +isWalkable() boolean
        #breakIntoFloor() Tile
    }
    class IndestructibleBlock {
        onExplosion returns STOP
    }
    class DestructibleBlock {
        onExplosion returns DESTROY
        +afterDestroyed() Tile
    }
    class ReinforcedBlock {
        DESTROY if breaksReinforced, else STOP
        +afterDestroyed() Tile
    }
    Tile <|.. FloorTile
    Tile <|.. IceTile
    Tile <|.. ExitTile
    Tile <|.. Block
    Block <|-- IndestructibleBlock
    Block <|-- DestructibleBlock
    Block <|-- ReinforcedBlock
    Block ..> FloorTile : becomes when destroyed

    class TileFactory {
        -Map~Character, Function~ symbols
        +fromSymbol(char, Position) Optional~Tile~
    }
    class TextMapLoader {
        +load(Path) MapData
        +readRows(Path) List~String~
        +parse(String, List~String~) MapData
    }
    class MapRulesValidator {
        +validate(MapData)
        +problems(MapData) List~String~
    }
    class Reachability {
        ~from(Position) Set~Position~
    }
    MapRulesValidator ..> Reachability
    PowerUpDropSystem ..> Reachability
    MapLoader <|.. TextMapLoader
    MapValidator <|.. MapRulesValidator
    TextMapLoader --> TileFactory

    class PowerUp {
        -PowerUpType type
        +collect(PlayerAgent, GameWorld)
    }
    class PowerUpType {
        <<enumeration>>
        BOMB_UP
        FIRE_UP
        SPEED_UP
        REMOTE_DETONATOR
        HEART
        +symbol() char
        +apply(PowerUpReceiver)
    }
    class PowerUpDropSystem {
        +double DROP_CHANCE = 0.3$
        +install(GameWorld)
    }
    Entity <|-- PowerUp
    Collectible <|.. PowerUp
    PowerUp --> PowerUpType
    GameSystem <|.. PowerUpDropSystem
    PowerUpDropSystem ..> PowerUp : spawns on BlockDestroyed

    class MapDesigner {
        <<interface>>
    }
    class MapEditor {
        -Grid~Character~ draft
        +place(Position, char)
        +validate() List~String~
        +load(Path)
        +save(Path)
    }
    MapDesigner <|.. MapEditor
    class MapWriter {
        +save(Grid~Character~, Path)
    }
    MapEditor --> MapWriter
    MapEditor --> MapRulesValidator
    MapEditor --> TextMapLoader
```

## Spec attribute checklist

| Spec table | Attributes | Where |
| --- | --- | --- |
| F00.1 Game | currentMap, player, enemies, bombs, explosions, blocks, powerUps, score, timer, gameState | `Game` accessors (diagram 3); `blocks` is the tile grid |
| F01.1 Player | position, direction, lives, bombCapacity, activeBombs, blastRange, speed, invulnerable, remoteUnlocked | `Player` (diagram 4); `position` from `Entity` |
| F02.1 Bomb | position, type, owner, fuseTime, blastRange, active | `Bomb` (diagram 4); `position`, `active` from `Entity` |
| F03.1 Explosion | position, blastRange, duration, owner, active | `Explosion` (diagram 4) |
| F04.1 Block | position, active | `Block` (diagram 6) |
| F05.1 Enemy | position, health, speed, scoreValue, active | `Enemy` (diagram 5); `position`, `active` from `Entity` |
| F05.3.1 Boss | maxHealth, currentPhase, direction, attackPattern, attackCooldown, vulnerable | `BossEnemy` (diagram 5); `maxHealth`, `direction` from `Enemy` |
| F06.1 Power-Up | position, type, active | `PowerUp` (diagram 6) |

## Required concepts in the diagrams

| Concept | Shown by |
| --- | --- |
| Inheritance | `Entity` → `Enemy` → `BossEnemy` → `Mantis`; `Bomb` → 3 bombs; `Block` → 3 blocks; `MenuState` → 3 screens; `NangorBlastException` → 3 exceptions |
| Abstract class / interface | Abstract: `Entity`, `Bomb`, `Enemy`, `BossEnemy`, `Block`, `MenuState`. Interfaces: `Tile`, `GameWorld`, `PlayerAgent`, `Hostile`, `Collectible`, `DamageSource`, `Command`, `View`, `InputSource`, `SessionState`, `EnemyBehavior`, `AttackPattern`, `MapDesigner`, factories |
| Polymorphism | `Entity.update` / `onHit`; `Tile.onExplosion` / `onEnter`; `SessionState.handle`; `Command.execute`; `AttackPattern.execute` |
| Generics | `Grid<T>`, `EventBus.subscribe(Class<E>, Listener<E>)`, `Optional<…>` |
| Exceptions | `NangorBlastException` hierarchy (diagram 2c) |
| Collections | `Map<EntityKind, List<Entity>>`, `Queue<InputEvent>`, `Map<InputEvent, Binding>`, `List<AttackPattern>`, `Set<Position>` |
| Concurrency | `GameLoop`: `ConcurrentLinkedQueue`, `AtomicReference<GameSnapshot>`, `CountDownLatch`, named `game-loop` thread; `Runner` input and render threads |

| Design pattern | Classes |
| --- | --- |
| MVC | Diagram 1; `Game` (model), `GameSession` + `GameLoop` (controller), `CliView` / `GuiLauncher` (view) |
| State | `SessionState` and its screens; `BossEnemy` with `AttackPhase` |
| Strategy | `EnemyBehavior`, `AttackPattern` |
| Factory | `PlayerFactory`, `EnemyFactory`, `BombFactory`, `TileFactory` |
| Observer | `EventBus`, `Listener`, `ScoreKeeper`, `EventLogger`, `PowerUpDropSystem` |
| Command | `Command`, `Move`, `PlaceBomb`, `SelectBomb`, `Detonate`, `KeyBindings` |
