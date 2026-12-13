# Edit mode — design

Date: 2026-11-09. Status: draft for review.

## Intent

Desktop TripleA has an "Edit mode": the player whose turn it is can change the game state by hand
(add or remove units, change owners, PUs, techs, damage, politics) and move units without the
rules. The mobile app has none of it. Players use it for three things (user's words):

1. **House rules**: multiplayer groups agree on custom rules the engine does not know and enforce
   them with edits.
2. **Fixing mistakes**: a wrong move, a misplaced unit, a missed purchase, without restarting.
3. **Scenario building**: setting up custom start positions on existing maps.

Edits must stay visible: every edit is written to the game history (engine behaviour, unchanged),
so a saved game shows what was changed.

## Scope

- **Branch `main`**: edit mode works in games played on one device (single player and hotseat).
- **Branch `develop`, later, not part of the main release**: edit mode in Play by Forum games
  (`docs/superpowers/specs/2026-11-05-play-by-forum-design.md`). Nothing in this design may block
  that, but it is not built now.
- **Out of scope**: online games through the game server (`protocol/`, `online/`,
  `online-client/`). No protocol message is added. Claude's call: edit mode is not offered in an
  online game.
- **All desktop edit operations ship in the first release** (user decision):

| Tool | Engine call (`IEditDelegate`) | Needs a territory |
|---|---|---|
| Add units | `addUnits(Territory, Collection<Unit>)` | yes |
| Remove units | `removeUnits(Territory, Collection<Unit>)` | yes |
| Change owner | `changeTerritoryOwner(Territory, GamePlayer)` | yes |
| Unit damage | `changeUnitHitDamage` and `changeUnitBombingDamage` (`IntegerMap<Unit>, Territory`) | yes |
| PUs / resources | `changeResource(GamePlayer, String, int)` | no |
| Techs | `addTechAdvance` / `removeTechAdvance(GamePlayer, Collection<TechAdvance>)` | no |
| Politics | `changePoliticalRelationships(Collection<Triple<GamePlayer, GamePlayer, RelationshipType>>)` | no |
| Free moves | none: `MoveValidator` skips most rules in edit mode; the app lifts its own movement-left filter (own units only, see below) | — |

`addComment` (desktop's comment panel) is not part of this feature.

## What already exists (recon, 2026-11-09)

- The mobile engine has desktop's `EditDelegate`, `EditValidator` and `IEditDelegate` unchanged
  (one Java 17 rewrite in `EditValidator`, same result). `TripleA.startGame` adds an `edit`
  delegate to every game, so it exists in every map and save. It is persistent: callable in any
  step, it does not take a step of its own.
- Every operation validates itself (`EditValidator`) and returns an error string or `null`. Every
  operation logs a history event with its own text ("Adding units owned by Russians to Karelia:
  2 infantry", "Turning on Edit Mode", ...). Nothing in the engine needs to change for history.
- The on/off flag is the game property `EditMode` (`Constants.EDIT_MODE`), set through
  `setEditMode(boolean)`. It is game data, so it is saved with the game. `ServerGame` already
  switches it off when the turn passes to an AI player.
- The engine's rules (`MoveValidator`, casualty selection, SBR) already honour the flag; the app's
  casualty handling does not (see Battles).
- `setEditMode` and every edit are refused unless the delegate bridge's remote player is the
  current step's player (`EditDelegate.checkPlayerId`).
- The app can reach the delegate like `MoveHelper` reaches the move delegate:
  `session.getRemoteDelegate("edit", IEditDelegate::class.java)`.
- Every game-data change already bumps `GameController.dataVersion`, so the map redraws after an
  edit without extra work.
- Desktop reference: `game-headed/.../ui/EditPanel.java` (the actions and dialogs),
  `TripleAPlayer.java:205/243` (edit enabled only during the human's own steps),
  `TripleAFrame.showEditMode`.

## Behaviour (decided with the user)

### Switching on and off

- Entry in the game menu (⋮): **"Edit mode"**. Offered only while the map is free in a human
  player's own phase (Claude's call after the builder check): move, place and end-turn, plus
  purchase, politics and user actions through their "show map" escape. Not offered during battle
  questions (battle list, casualties, retreat, scramble, ...), tech rolls, or AI turns. These are
  always the step player's own requests, so in hotseat only the player whose turn it is can edit,
  and edits are logged under that player.
- While on: the top bar turns red and reads **"EDIT MODE"** with a ✕ to switch it off; the map
  gets a red frame. In landscape, where there is no top bar, the red frame and the strip (below)
  carry the signal; Claude's call: a small red "EDIT MODE" chip with ✕ at the map's top edge.
- Like desktop: the flag is saved with the game, and the engine switches it off when an AI player
  takes its turn. When a save that has edit mode on is loaded, the app shows edit mode on.
- Turning it on or off is itself a history entry (engine text).

### Tool strip (layout option C, chosen by the user)

- A column of tool buttons floats on the map, top right (Claude's call: where the map has the
  most room; in landscape at the map's right edge next to the panel). Tools: add units, remove
  units, change owner, unit damage, PUs, techs, politics. Icons with content descriptions.
- The strip is only shown while edit mode is on. The details panel below / beside the map stays
  as it is.

### Territory tools (add, remove, owner, damage)

- Tapping a tool selects it (highlighted). A hint on the map says what to do, e.g.
  "Add units: tap a territory".
- Each tap on a territory opens that tool's dialog for that territory:
  - **Add units**: choose the owner (players list, default the current player), then unit types
    and a count for each.
  - **Remove units**: choose which of the territory's units go (per type and owner, with counts).
  - **Change owner**: choose the new owner from the players list.
  - **Unit damage**: the territory's units that can take damage, each with its hit damage
    and, where the map uses unit bombing damage, its bombing damage.
- The tool **stays active** after an edit, so many territories can be edited in a row (scenario
  building). Tapping the active tool again puts it away.
- With no tool active, the map behaves as normal: select and move.

### Free moves (user decision 2b)

- In edit mode the player moves **their own units** without the rules and without movement
  limits: units with no movement left can move too. The engine's `MoveValidator` already skips
  the rules; the app's own filters (`MoveHelper.movableUnits`, `scrollerStops`, `plan()`) must
  drop the movement-left limit in edit mode. Other players' units are not movable (unlike desktop);
  they are fixed with remove and add.

### Battles (user decision 1b)

- In edit mode the engine asks for casualties with a count of 0 (desktop shows a free chooser) and
  lets the attacker set bombing-raid dice; the app has neither dialog, so a battle fought in edit
  mode kills nothing. The app does not build those dialogs. Instead, when a battle is about to be
  fought (the battle list, `BattleRequest`) while edit mode is on, it warns: **"Edit mode is on:
  battles would not kill anything. Turn off edit mode to fight normally."** with the button
  **"Turn off edit mode"**. (Changed during the build: "Fight anyway" was dropped, because a
  casualty question asked in edit mode could not be confirmed and hung the game. Casualty
  questions that still come up in edit mode, e.g. AA fire or a hotseat defender, accept any
  selection from 0 up to the listed units.)

### Player tools (PUs, techs, politics)

- They need no territory and open their dialog right away:
  - **PUs / resources**: player, resource, new amount.
  - **Techs**: player, then add or remove technologies (only offered when the map uses tech).
  - **Politics**: the relationship between each pair of players, changeable. Desktop warns that
    this is not validated; the dialog says so too.

### Errors and undo

- When the engine refuses an edit it returns a message; the app shows it (snackbar or the
  dialog), and nothing changes.
- **Edits cannot be undone** (as on desktop). A wrong edit is fixed with another edit. Moves made
  in edit mode stay undoable like any move.

## Constraints

- Engine rules (`.claude/rules/engine.md`): no change to copied engine code unless unavoidable,
  marked with a comment; new engine-side code goes in `org.triplea.mobile`. Save compatibility:
  no `Serializable` class changes (none expected: the flag and history are existing data).
- App rules (`.claude/rules/app.md`): edits run on a background thread, never wait on the game
  thread from the main thread; reading `GameData` for the dialogs takes the read lock.
- Edits are called while the game thread waits for the human (a pending `UiRequest`); the edit
  delegate's player check passes because the bridge's player is the current step's player.
- Engine coverage stays at game level: extend `HumanPlayerFlowTest` (e.g. switch edit mode on,
  add units, check the territory and the history entry).
- `docs/DEVELOPMENT.md` gets a short section on edit mode.
- Play by Forum (develop) later: an edit made in a PBF turn travels in the save and its history,
  so this design needs no PBF-specific data.

## Left to the builder

- Icons, exact placement of the strip next to the existing overlays (unit scroller, territory
  chip, zoom buttons) in both orientations.
- Whether the dialogs reuse the existing unit chooser / casualty-style choosers or are new Compose
  dialogs; how unit lists are grouped.
- Whether a small `org.triplea.mobile` helper wraps `IEditDelegate`, or the app calls it directly
  like `MoveHelper` does.
- How the app learns "edit mode is on" (read the property on each `dataVersion` change, or
  otherwise).
