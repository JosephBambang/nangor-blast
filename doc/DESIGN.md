---
version: alpha
name: Nangor Blast
description: Visual rules for a grid-based Bomberman game shown in a terminal (Lanterna) and in a JavaFX window. One glyph and one color per game object, shared by both views.
colors:
  background: "#0B1220"
  floor: "#1C2A3F"
  wall: "#5B6B82"
  destructible: "#A8743A"
  reinforced: "#8C8FA3"
  ice: "#7FD4F5"
  exit: "#3DDC84"
  player: "#FFFFFF"
  player-two: "#FFD34D"
  enemy: "#F2545B"
  boss: "#C77DFF"
  bomb: "#F5F5F5"
  bomb-pumped: "#FF7AB6"
  bomb-remote: "#B8C0FF"
  explosion: "#FF9F1C"
  warning: "#FFE600"
  powerup: "#4ADE80"
  skin: "#F2C9A0"
  hud-text: "#E6EDF3"
  hud-muted: "#8B98A9"
  danger: "#FF4D4D"
typography:
  tile:
    fontFamily: monospace
    fontSize: 1rem
    fontWeight: 700
    lineHeight: 1
  hud:
    fontFamily: monospace
    fontSize: 1rem
    fontWeight: 400
    lineHeight: 1.2
  title:
    fontFamily: monospace
    fontSize: 1.5rem
    fontWeight: 700
    lineHeight: 1.2
rounded:
  none: 0px
  sm: 4px
spacing:
  cell: 2ch
  tile: 48px
  sm: 8px
  md: 16px
components:
  tile-floor:
    glyph: "."
    textColor: "{colors.floor}"
    backgroundColor: "{colors.background}"
  tile-wall:
    glyph: "#"
    textColor: "{colors.wall}"
  tile-destructible:
    glyph: "D"
    textColor: "{colors.destructible}"
  tile-reinforced:
    glyph: "R"
    textColor: "{colors.reinforced}"
  tile-ice:
    glyph: "I"
    textColor: "{colors.ice}"
  tile-exit:
    glyph: "X"
    textColor: "{colors.exit}"
  entity-player:
    glyph: "P"
    textColor: "{colors.player}"
  entity-player-invulnerable:
    glyph: "P"
    textColor: "{colors.hud-muted}"
  entity-player-two:
    glyph: "Q"
    textColor: "{colors.player-two}"
  entity-player-two-invulnerable:
    glyph: "Q"
    textColor: "{colors.hud-muted}"
  entity-enemy:
    glyph: "E"
    textColor: "{colors.enemy}"
  entity-boss:
    glyph: "B"
    textColor: "{colors.boss}"
  entity-boss-vulnerable:
    glyph: "B"
    textColor: "{colors.background}"
    backgroundColor: "{colors.boss}"
  entity-bomb-normal:
    glyph: "o"
    textColor: "{colors.bomb}"
  entity-bomb-pumped:
    glyph: "O"
    textColor: "{colors.bomb-pumped}"
  entity-bomb-remote:
    glyph: "@"
    textColor: "{colors.bomb-remote}"
  effect-explosion:
    glyph: "*"
    textColor: "{colors.explosion}"
  effect-warning:
    glyph: "!"
    textColor: "{colors.warning}"
  powerup-bomb:
    glyph: "+"
    textColor: "{colors.powerup}"
  powerup-fire:
    glyph: "f"
    textColor: "{colors.powerup}"
  powerup-speed:
    glyph: "s"
    textColor: "{colors.powerup}"
  powerup-remote:
    glyph: "r"
    textColor: "{colors.powerup}"
  powerup-heart:
    glyph: "h"
    textColor: "{colors.powerup}"
  hud-bar:
    textColor: "{colors.hud-text}"
    backgroundColor: "{colors.background}"
    padding: "{spacing.sm}"
  hud-timer-low:
    textColor: "{colors.danger}"
  menu-item:
    textColor: "{colors.hud-muted}"
  menu-item-selected:
    textColor: "{colors.background}"
    backgroundColor: "{colors.hud-text}"
  editor-cursor:
    textColor: "{colors.background}"
    backgroundColor: "{colors.hud-text}"
  message-error:
    textColor: "{colors.danger}"
---

## Overview

A cold, dark arena where anything dangerous is warm and bright. The background and floor recede; ice is the only cool highlight; enemies, explosions, and warnings use red, orange, and yellow so a threat reads at a glance. The CLI is the reference view: every object is one glyph in one color. The GUI draws the same objects in the same colors on a square grid, as shapes in place of the glyphs.

Glyphs follow the spec legend (F07.2). The spec defines no glyph for these, so the group added them: `o`, `O`, and `@` for the Normal, Pumped, and Remote bombs, `Q` for the second player, and the inverted `B` for a vulnerable boss. Spec F02.3 #10 requires each bomb type to look different, so each bomb has its own glyph and its own color (C-08).

## Colors

- `{colors.background}` and `{colors.floor}` for empty space. Nothing important uses them.
- `{colors.wall}`, `{colors.destructible}`, and `{colors.reinforced}` for the three block types; they must stay distinguishable from each other without relying on the glyph alone.
- `{colors.ice}` for Ice Tiles only.
- `{colors.exit}` for the exit; `{colors.powerup}` for every power-up.
- `{colors.player}` and `{colors.player-two}` for players; `{colors.hud-muted}` while a player is invulnerable.
- `{colors.enemy}` for Normal Enemies and Hatchlings; `{colors.boss}` for Mantis.
- `{colors.bomb}`, `{colors.bomb-pumped}`, and `{colors.bomb-remote}` for the Normal, Pumped, and Remote bombs; each bomb type keeps its own color.
- `{colors.explosion}` for active explosions and boss attack tiles; `{colors.warning}` for the 1-second warning.
- `{colors.danger}` for error messages and a timer under 30 seconds.

## Typography

Monospace everywhere so the grid stays aligned. `tile` is bold so entities stand out from the floor. `hud` is regular weight. `title` is for the main menu and the WIN and LOSE screens. In the terminal the font is the user's terminal font; size tokens apply to the GUI.

## Layout

```text
+----------------------------------------------+
| LIVES 3   SCORE 0000   TIME 300              |   status row
| BOMB NOR  CAP 1  RANGE 1                     |   one row per player
| MANTIS HP 8/8  PHASE 1                       |   boss row
+----------------------------------------------+
|                                              |
|            14 x 10 map grid                  |   each tile = {spacing.cell} wide in CLI,
|                                              |   {spacing.tile} square in GUI
+----------------------------------------------+
| message line: errors, hints                  |   1 row
+----------------------------------------------+
```

- The HUD always shows lives, score, timer, and the selected bomb type (F02.3 #3, F08, F09.3). In co-op the status row shows lives per player and there is one bomb row per player.
- The boss row shows Mantis's health and phase, and `VULNERABLE!` during the damage window.
- Pause and game-over menus are a box drawn over the center of the map.
- Text is shared by both views through `nangorblast.view.HudText`; glyphs and colors through `nangorblast.view.Palette`.
- The map is centered. A tile is two characters wide in the CLI so it looks square.
- Draw order on one tile, top wins: warning or explosion → player → boss → enemy → bomb → power-up → tile.
- Menus are a centered vertical list with the title above.

## Elevation & Depth

The CLI is flat; depth is expressed only by draw order. The GUI adds a soft shadow under every entity and crate, and gradients between lighter and darker shades of the object's own token.

## Shapes

Tiles are square with `{rounded.none}`. In the GUI every object has its own drawn shape:

| Object | Shape |
| --- | --- |
| Floor, wall, Destructible, Reinforced, Ice, exit | Snowy ground, stone bricks, wooden crate, riveted plate, glossy ice, doorway with an arrow |
| Player | Polar explorer with a trapper hat, goggles, and a backpack; the parka has the player's color, the scarf is green for player 1 and red for player 2; `{colors.skin}` is used only here |
| Normal Enemy, Hatchling | Frost beetle seen from above, turned to its direction |
| Mantis | Triangular head, two scythes, long body |
| Normal, Pumped, Remote Bomb | Round with a fuse; larger with studs; square box with an antenna and a blinking light (F02.3 #10) |
| Power-ups | A green card with a bomb, flame, lightning bolt, antenna, or heart |
| Explosion, warning | A fireball that fills the tile; a dashed frame with an exclamation mark |

The shapes are original drawings in code (`TilePainter`, `EntityPainter`); the game has no image files.

## Components

- **Tiles**: one component per tile type; a destroyed block becomes `tile-floor`.
- **Entities**: `entity-player-invulnerable` (and `entity-player-two-invulnerable`) replaces the player component for the 1.5 s after respawn. `entity-boss-vulnerable` replaces `entity-boss` during the 4 s damage window so the player knows when to attack.
- **Bombs**: a placed bomb uses `entity-bomb-normal`, `entity-bomb-pumped`, or `entity-bomb-remote` for its `BombType` and keeps it until it explodes; changing the selection does not change it (F02.3 #4, #10).
- **Effects**: `effect-warning` marks every tile of an upcoming boss attack for 1 s, then becomes `effect-explosion` colored tiles for the attack duration.
- **Motion (GUI)**: an entity glides to the next tile in at most 0.25 s (Mantis 0.12 s); respawns and jumps are immediate. The rules use the tile in the snapshot, so a glide is drawing only. Pausing freezes every animation.
- **HUD**: `hud-timer-low` applies below 30 s. The GUI shows lives as hearts, and the timer and Mantis's health as bars with the number next to them.
- **Map Maker**: `editor-cursor` inverts the highlighted cell in the CLI and frames it in the GUI. The four lines above the map show the brush, the slot, and the keys in place of the HUD; the CLI shows messages below the panel because they can be longer than it.
- **Menu**: exactly one `menu-item-selected` at a time.
- **Messages**: `message-error` for invalid input and invalid map errors.

## Do's and Don'ts

- **Do** take every color from this file in both views, every glyph in the CLI, and every shape in the GUI.
- **Do** keep the game readable without color: every state change also changes a glyph or inverts the cell.
- **Do** add a token here first when a new object needs a glyph or color.
- **Do** change this file, `nangorblast.view.Palette`, and both views in the same change whenever a glyph or color changes.
- **Don't** print anything to the terminal outside the renderer; log to a file instead.
- **Don't** reuse `{colors.warning}` or `{colors.explosion}` for anything harmless.
