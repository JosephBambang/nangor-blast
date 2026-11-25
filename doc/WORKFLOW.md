# Workflow: Nangor Blast

How the team and any coding agent work on this repository. Scope is in `PRD.md`, the technical plan in `ARCHITECTURE.md`, class names in `CLASS-DIAGRAM.md`, visual rules in `DESIGN.md`, and live status in `TODO.md`. The course spec `IF2010_Spesifikasi_Tugas_Besar.md` overrides every other document.

## Schedule

Re-planned on 22 Nov 2026 (option C): every task keeps its owner and gets a first-PR date. A task that misses its date moves to the lead under the fallback rule below. Every bonus stays in scope. On 25 Nov the lead moved every Phase 1 first-PR date and I-01 to 28 Nov; Phase 2 and later dates are unchanged.

| Phase | Dates (2026) | Goal | Exit check |
| --- | --- | --- | --- |
| 0 Foundation | 12 to 14 Nov | Documents, scaffold, `core` contracts, stub skeleton | C-02 Done |
| Milestone 1 | by 17 Nov 20.10 | Asistensi 1, class-diagram PDF, task-division PDF, assistant invited | Done (submitted) |
| 1 MVP | 22 to 28 Nov | First PR for P-01, A-01, E-01, W-01, W-03, P-02, A-04 by 28 Nov | I-01 on 28 Nov: menu to `WIN` or `LOSE` with the real streams |
| 2 Full mandatory | 26 to 30 Nov | A-02, A-03, E-02 to E-05, W-02, W-04, W-05, C-08 | I-02 on 30 Nov: feature freeze, US-01 to US-09 pass |
| 3 Bonus | 26 Nov to 2 Dec | B-02 starts after A-04, B-04 after P-02, B-03 after W-02; B-01 final check after I-01; B-05 audit after I-02 | Every bonus merged by 2 Dec |
| 4 Release | 1 to 4 Dec | Asistensi 2 (contact the assistant by 1 Dec, held by 3 Dec), I-03 full test, buklet, log activity, release | M-10 before 4 Dec 20.10 |

## Fallback

The lead is responsible for a playable game with every bonus. At each checkpoint (I-01, I-02, I-03) the lead runs `skills/integration-check/SKILL.md` on `main`; its result decides which tasks the fallback rule applies to.

- **Mandatory tasks.** A Phase 1 task with no merged PR by its first-PR date, or any Must task not Done at I-01 (28 Nov) or I-02 (30 Nov), is taken over by the lead with a minimal implementation on a `feature/` or `fix/` branch.
- **Bonus tasks.** A bonus with no merged PR by 1 Dec is taken over by the lead, with Arion as backup because Arion holds no bonus task.
- The original owner is told first and keeps the task only with a concrete finish time within 24 hours.
- Takeovers are recorded in `TODO.md` and in the log activity of both people.
- A bonus merges only when every mandatory test still passes. A bonus never breaks a mandatory feature.

## Ownership and Independence

- Each member owns the packages listed in `ARCHITECTURE.md` and edits only those.
- A stream package imports `nangorblast.core` and itself, nothing else. Streams interact through `GameWorld` and `EventBus`.
- `core` was written by the lead in Phase 0 and is frozen. To change a contract, open an issue or PR for the lead; do not work around it locally.
- Develop and unit-test against `FakeWorld` and the stubs. Never wait for another stream to finish.
- If you need something from another stream, ask for a `core` contract change instead of importing their class.
- New classes take their names from `CLASS-DIAGRAM.md`. When a class name or relation must change, the owner updates their diagram in the same PR.

## Code Conventions

- **Package boundary.** A stream package imports `nangorblast.core` and itself only. Only `engine` references concrete classes from several streams, in `engine.Wiring`.
- **Single writer.** Only the `game-loop` thread mutates game state. Input code enqueues a `Command`; views read a `GameSnapshot`. Do not add locks to game state.
- **Time.** Every duration is driven by the tick's delta time. Never use `Thread.sleep` or wall-clock time inside game rules, or pause breaks.
- **No magic numbers.** Spec constants (fuse 3 s, explosion 0.5 s, and so on) are named constants; tunable values come from `config/`.
- **Polymorphism over type checks.** Add behavior through `Tile`, `Bomb`, `EnemyBehavior`, or `AttackPattern` implementations; avoid `instanceof` chains and `switch` on type.
- **Errors.** Throw the project's exceptions (`MapLoadException`, `InvalidMapException`, `InvalidConfigException`); never swallow an exception silently.
- **Logging.** Use SLF4J. Never call `System.out.println` during play; it corrupts the terminal screen.
- **Naming.** Classes follow `CLASS-DIAGRAM.md`; attributes follow the spec tables where they exist. Code and comments are in English.
- **Tests.** Every game rule gets a JUnit test that runs without a terminal.
- **Traceability.** Cite the spec section in a short comment where a rule is implemented, for example `// F03.2 #8`.
- **Visuals.** Glyphs and colors come from `DESIGN.md` through `view.Palette`. When a glyph or color changes, update `DESIGN.md`, `Palette`, and both views in the same change.

## Do Not

- Edit another owner's package; propose the change to its owner.
- Change a `core` contract without the lead's approval.
- Add a dependency without the lead's approval.
- Import Lanterna or JavaFX outside `view` and `input`.
- Implement other maps, bosses, or tiles (Water, Lava, Laser, Switch, Gate); they are out of scope.
- Push to `main` directly.
- Mark a `TODO.md` row `Done` without checking its completion criteria.
- Commit `project-setup/`, `SESSION-SUMMARY.md`, `.superpowers/`, `build/`, or `logs/`; `.gitignore` excludes them.

## Branches

| Branch | Use |
| --- | --- |
| `main` | The only long-lived branch: integration target of every PR, and the source of the `v1.0.0` release. Protected: changes arrive only through PRs. |
| `feature/<stream>-<ID>-<slug>` | One task per branch. Streams: `core`, `arsenal`, `enemy`, `world`, `gui`, `editor`. |
| `fix/<ID>-<slug>` | Fix for a bug found during integration. |
| `docs/<slug>` | Documents, diagrams, buklet. |

The team dropped the `develop` branch on 22 Nov 2026 to keep one integration branch for the last 12 days; every commit of `develop` is in `main`. Because `main` is also what gets released, a PR merges only when `make test` passes and the game still starts from the main menu.

Examples: `feature/core-C-08-bomb-sprites`, `feature/arsenal-A-04-explosion`, `feature/enemy-E-04-mantis-jump-slam`, `feature/world-W-04-ice-tile`, `feature/gui-B-01-javafx-view`, `feature/editor-B-03-map-maker`.

Rules:

1. Branch from the latest `main`; rebase on `main` at least daily.
2. Keep a PR to one task ID. Title it like a commit message, for example `feat(bomb): add explosion propagation and chain reaction (A-04)`.
3. A PR targets `main`, needs green tests, and needs one approval from the lead. The lead's own PRs need one approval from any member.
4. Squash-merge into `main`. Delete the branch after merging.
5. Never push directly to `main`.
6. Commit messages follow the format below.

## Commit Messages

Format: `<type>(<scope>): <summary> (<ID>)`

- **type:** one of the table below.
- **scope:** the stream or area: `core`, `engine`, `input`, `cli`, `gui`, `player`, `bomb`, `enemy`, `world`, `editor`, `build`, `docs`. Optional when the change is repository-wide.
- **summary:** imperative mood, lower case, no trailing period, at most 72 characters for the whole first line.
- **ID:** the task ID from `TODO.md`, when the commit belongs to a task.

| Type | Use for |
| --- | --- |
| `feat` | A new game feature or behavior |
| `fix` | A bug fix |
| `docs` | Documentation only (Markdown, diagrams, buklet, log activity) |
| `test` | Adding or correcting tests, no production code change |
| `refactor` | Code change that neither fixes a bug nor adds a feature |
| `perf` | Performance improvement |
| `style` | Formatting only, no logic change |
| `build` | Gradle, `Makefile`, dependencies |
| `ci` | CI configuration |
| `chore` | Maintenance that fits none of the above (`.gitignore`, config files) |
| `revert` | Reverting an earlier commit |

Examples:

```text
feat(bomb): add explosion propagation and chain reaction (A-04)
fix(world): stop ice slide before an obstacle (W-04)
test(enemy): cover chase-to-patrol transition (E-02)
build: add gradle wrapper and makefile targets (C-01)
docs: align documents with spec v1.2 and move to doc folder (D-01)
```

Further rules:

- One logical change per commit. Explain the why in the body when it is not obvious, separated from the first line by a blank line.
- A change that breaks a `core` contract adds `!` after the scope and a `BREAKING CHANGE:` footer, for example `feat(core)!: add player id to Command`.
- PR titles use the same format, because the squash merge turns the PR title into the commit on `main`.

## Definition of Done

A task is `Done` when all of these hold:

1. Its completion criteria in `ARCHITECTURE.md` and the related acceptance criteria in `PRD.md` are checked, using `skills/verify-feature/SKILL.md`.
2. Unit tests cover the rules it implements, and `make test` passes.
3. The package boundary rule holds (no imports from another stream).
4. The game still runs from the main menu on `main` after the merge.
5. The owner can explain every class in the change without notes (spec Pedoman 8).
6. The row in `TODO.md` is updated with what was verified.
7. The owner added a line to their log activity file.

## Log Activity

Each member keeps `doc/log/<name>.md` in the spec format (`Waktu | Kegiatan | Hasil`) and adds a row whenever they work. The lead merges these into one PDF in `doc/` for Milestone 2. Entries are the member's own words.

## Asistensi

- Contact the assistant at least 24 hours before the requested time.
- Bring specific questions; the open ones are under Pending decisions in `PRD.md`.
- Every attendee fills in the asistensi form within 1 hour, with proof of attendance, in their own words.

## Rules for Coding Agents

The repository has no `CLAUDE.md` or `AGENTS.md`. An agent starts every session by reading this file, then `TODO.md`, then the documents the task needs.

- **Proceed within scope.** Work on clear tasks inside the owner's packages and the agreed scope, following the code conventions and the Do Not list above.
- **Ask when a decision matters.** Ask before changing a `core` contract, adding a dependency, expanding scope, or resolving a spec ambiguity listed as pending in `PRD.md`. When a request is ambiguous, ask before coding.
- **Verify completion.** Apply the definition of done. A change is verified when `make test` passes and the game runs from the main menu. Report the commands run and their results; state plainly anything not verified.
- **Hand off Git commands.** The user stages, commits, and pushes; the agent never does, including through other tools. After changes, summarize the work and give, in this order:
  1. `git add -- <changed-file-path>`
  2. `git diff --cached`
  3. `git commit -m "<type>(<scope>): <summary> (<ID>)"`
  4. `git push origin <branch>`, with the branch name from the table above.
- **Keep documents current.** When a decision changes, update the source document and the affected `TODO.md` rows in the same change.
