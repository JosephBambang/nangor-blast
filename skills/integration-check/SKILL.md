---
name: integration-check
description: Use at a Nangor Blast integration checkpoint (I-01 on 28 Nov, I-02 on 30 Nov, I-03 before the release) to run the manual test script on the integrated build on main and record which acceptance criteria pass.
---

# Integration Check

Play the integrated build from `main` and check it against the acceptance criteria in `doc/PRD.md`. Unit tests prove each stream alone; this script proves the streams work together (spec Pedoman 11). Report facts; do not fix code during the check.

## Inputs

- The checkpoint: `I-01` (MVP), `I-02` (feature freeze), or `I-03` (final, bonuses on).
- A clean checkout of `main` at the commit under test.
- `doc/PRD.md` for the acceptance criteria, `doc/TODO.md` for the rows to update, `config/game.properties` for the keys.

## Procedure

1. **Build and unit-test.** Run `make clean`, `make build`, `make test`. Record the test count and any failure verbatim. Stop the check if `make test` fails.
2. **Check the wiring.** `src/main/java/nangorblast/engine/Wiring.java` uses each merged stream instead of its stub. No class from `engine.stub` may remain in `src/main`.
3. **Play the script.** Run `make run` (and `make run-gui` for B01). Play each row of the scripts below that applies to the checkpoint. Default keys: `W A S D` move, `B` place, `N` / `E` / `R` select Normal / Pumped / Remote, `Q` detonate, `P` pause.
4. **Read the log.** Open `logs/nangor-blast.log`. Note every `ERROR` or `WARN` line and any stack trace.
5. **Record.** Write the result table (below) into the checkpoint's row in `doc/TODO.md` in one line per failing item, and apply the fallback rule in `doc/WORKFLOW.md` to every Must task that failed.

## Script: I-01 and later

| # | Story | Steps | Expected |
| --- | --- | --- | --- |
| 1 | US-01 | Start the game. Press `x`. | Menu shows Start Game, How to Play, Map Maker, Exit; `x` shows an error and the menu stays. |
| 2 | US-01 | Press `2`, then Esc. Press `1`, then Enter. | How to Play lists the keys from `config/game.properties`; Start Game asks for the mode with Hard highlighted, and Enter shows the White Glacier map, 1 player, 5 enemies, Mantis, `SCORE 0000`, `TIME 300`. |
| 3 | US-02 | Walk into a wall, a block, and an enemy. | The player does not enter any of them. |
| 4 | US-03 | Press `B` on a floor tile, step off, try to step back on. Wait. | A bomb appears with the Normal glyph; re-entry is refused, and the push kicks the bomb away if the tile behind it is free (B02); it explodes after 3 s in a plus shape for 0.5 s and frees the capacity. |
| 5 | US-03 | Place a bomb next to a Destructible Block `D`. | The block is destroyed; the explosion stops there; the tile becomes walkable. |
| 6 | US-04 | Stand in your own explosion. | One life lost; the player respawns at the spawn tile and is shown as invulnerable for 1.5 s. |
| 7 | US-05 | Let a Normal Enemy touch the player. Bomb an enemy. | Contact costs one life; the bombed enemy disappears and the score rises by 100. |
| 8 | US-08 | Lose all lives. | `GAME OVER` with the final score; Play Again starts a fresh game. |
| 9 | US-09 | During play press `P`, wait 5 s, resume. Pause again and choose Restart. | Timer, enemies, and fuses stand still while paused; Restart resets lives, score, timer, and the map. |

## Script: I-02 and later (adds to I-01)

| # | Story | Steps | Expected |
| --- | --- | --- | --- |
| 10 | US-02 | Walk onto an Ice Tile `I` from each side. | The player slides in the same direction until a normal tile or the tile before an obstacle; keys do not change the direction mid-slide. |
| 11 | US-03 | Press `E`, place a bomb; press `N`. | The HUD shows `BOMB PUM`; the placed bomb keeps the Pumped glyph after `N`; it explodes after 4.5 s with range +2. |
| 12 | US-03 | Press `R` before and after picking up a Remote Detonator `r`; place remote bombs; press `Q`. | Remote is refused before pickup; after pickup all of the player's remote bombs explode together on `Q`. |
| 13 | US-03 | Place two bombs within range of each other. | The first explosion detonates the second at once; each bomb explodes exactly once; the game does not freeze. |
| 14 | US-05 | Approach a chase enemy to within 3 tiles, then walk away. | It chases inside 3 tiles and returns to its patrol path outside. |
| 15 | US-06 | Fight Mantis through both phases. | Every attack shows `!` on its tiles for 1 s first; no attack repeats twice in a row while another is usable; Mantis is shown vulnerable only for 4 s after Scythe Swipe or Jump Slam; Normal and Remote deal 1, Pumped deals 2; phase 2 starts at 4 health with the F05.3.5 changes; Spiderling summons 3 Hatchlings (4 in phase 2). |
| 16 | US-07 | Destroy every `D` block; pick up each power-up type that drops. | About 3 in 10 blocks drop a power-up; Bomb Up, Fire Up, Speed Up, Heart respect their caps; effects stay after losing a life and reset on restart. |
| 17 | US-08 | Defeat all enemies and Mantis, then walk onto `X`. | `WIN`; the final score adds 100 per life left and 10 per second left. |
| 18 | US-01 | Start with a broken map file (`--config` pointing to a copy of `game.properties` whose `map.file` has two `P`). | An error names the problem and the game does not start. |

## Script: I-03 (adds to I-02, bonuses on)

| # | Story | Steps | Expected |
| --- | --- | --- | --- |
| 19 | US-B01 | Repeat rows 1, 2, 4, 8, 9 in `make run-gui`. | Same behavior in the window; the CLI still works afterwards. |
| 20 | US-B02 | Walk into a placed bomb. | It slides until blocked and explodes on its normal fuse. |
| 21 | US-B03 | Menu option 3. `N` for an empty room, `V`, `S`. `Esc`, `3` again, paint a valid map (arrows, Space, `Q`/`E`), `V`, `S`, `N`, `L`, `P`. | The invalid map is refused with the reason; the valid one plays. |
| 22 | US-B04 | Set `players=2`, play with both keymaps at once in `make run-gui` (a terminal repeats only the last held key). | Separate lives and power-ups; shared score and timer; `LOSE` only when both are out; `WIN` when one active player reaches the exit after the boss falls. |
| 23 | US-B05 | Compare the design-pattern table in `doc/ARCHITECTURE.md` with the code. | Every listed class exists and plays the stated role. |
| 24 | US-BXX | Play one game in each mode: Creative (stand in your own blast, wait past 300 s), Easy, Medium. Restart once. | Creative: no life is lost and the game does not end on time, a win has no bonus; Easy and Medium: enemies visibly slower, Mantis HP 4/4 and 6/6; restart keeps the mode; the HUD names the mode. |

## Output

Report in this order:

1. Checkpoint, commit hash, date, and who played.
2. `make test` result (test count, failures).
3. Stubs still wired, if any.
4. A table: row #, story, `Pass` or `Fail`, and for a failure what happened and the owning task ID.
5. `ERROR` and `WARN` lines from the log.
6. Tasks taken over under the fallback rule, if any.
