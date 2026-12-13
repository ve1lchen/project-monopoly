# Monopoly — Project Architecture

## Current Scope

This university project implements Monopoly in Scala 3 with sbt and ScalaTest.
The view layer provides console and Swing front ends, player selection, a Swing
menu and setup flow, a rendered game board, player status, and shared command
handling. Both game front ends use the same controller and view-state updates;
additional game rules remain incomplete.

## Components and Dependencies

```mermaid
flowchart LR
    Main["monopoly.main"] --> App["GameApplication"]
    App --> Selection["PlayerSelectionSession"]
    App --> Launcher["GameLauncher"]
    Selection --> ConsoleSelect["ConsolePlayerSelection"]
    Selection --> GUIApp["GUIApplication"]
    GUIApp --> Menu["MainMenu"]
    GUIApp --> Setup["GUISetup"]
    Setup --> Names["PlayerNamePanel"]
    Launcher --> Session["GameSession"]
    Session --> Controller["Controller / GameController"]
    Session --> ConsoleUI["ConsoleUI"]
    Session --> SwingUI["MonopolyGUI"]
    ConsoleUI --> Input["ConsoleInput"]
    ConsoleUI --> Presenter["GamePresenter"]
    Input --> Parser["ConsoleCommandParser"]
    Input --> Handler["CommandHandler"]
    SwingUI --> Presenter
    SwingUI --> Board["BoardPanel"]
    SwingUI --> Players["PlayerPanel"]
    SwingUI --> Actions["GameActionPanel"]
    Actions --> Handler
    Handler --> Controller
    Controller -. "notifies" .-> Presenter
    Presenter --> ConsoleRenderer["ConsoleRenderer"]
    Presenter --> Composite["CompositeRenderer"]
    Composite --> Board
    Composite --> Players
    Composite --> Actions
    ConsoleRenderer -. "implements" .-> Renderer["StateRenderer"]
    Composite -. "implements" .-> Renderer
    Board -. "implements" .-> Renderer
    Players -. "implements" .-> Renderer
    Actions -. "implements" .-> Renderer
    Controller --> Dice["Dice"]
    Controller --> State["GameState"]
    State --> Player["Player"]
    State --> BoardModel["Board"]
    BoardModel --> Field["Field"]
```

Solid arrows show composition or dependencies; dashed arrows show observer or
renderer-contract relationships. `ConsoleInput` parses console keys and dispatches
the shared commands; Swing actions dispatch those same commands directly.

| Component | Current responsibility and status |
|---|---|
| `GameApplication` | Composition root that wires player-selection components, launches game sessions and attaches both active game front ends. |
| `PlayerSelectionSession` | Coordinates selection UIs; the first valid submission stops the selection components and starts the game flow. |
| `GameLauncher` / `GameSession` | Create the controller for selected players and manage the attached game UIs' lifecycle. |
| `ManagedLifecycle` / `ManagedSession` | Provide idempotent component lifecycle and lifecycle coordination for attached screens and game UIs. |
| `GUIApplication` | Switches between the Swing main menu and player setup screens. |
| `MainMenu` / `GUISetup` | Provide menu and player setup screens; `PlayerNamePanel` manages the editable player-name fields. |
| `ConsolePlayerSelection` | Reads and validates console player count and names before submitting a selection. |
| `ConsoleUI` | Composes console input, the shared presenter and console rendering, and owns the front-end lifecycle. |
| `ConsoleInput` | Owns the console read/parse/dispatch loop and stops on exit, EOF or game over. |
| `ConsoleCommandParser` | Maps console keys `1`–`5` to the shared `Command` values. |
| `CommandHandler` | Maps shared commands to controller operations for both front ends. |
| `MonopolyGUI` | Composes the Swing board, player display and action controls with the shared presenter. |
| `BoardPanel` | Renders board fields, prices and player markers. |
| `PlayerPanel` | Renders player names, balances, positions and the current-player marker. |
| `GameActionPanel` | Binds Swing buttons to shared commands and updates their enabled state from `ViewState`. |
| `GamePresenter` | Observes controller changes and sends the current `ViewState` to the configured renderer. |
| `CompositeRenderer` / `StateRenderer` | Fan out and define the shared state-rendering contract; Swing composes board, player and action renderers. |
| `ViewState` | Shared snapshot of the current `GameState` and undo/redo availability used by renderers. |
| `ConsoleRenderer` | Renders the console game screen and the results screen when the game is over. |
| `Player` | Immutable player data; `pay`, `receive` and `changePosition`. Jail, vacation and bankruptcy flags are stored, but their rules are unfinished. |
| `Dice` | Interface for rolling two dice. `RandomDice` generates values; `FixedDice` supplies deterministic values for tests. |
| `GameState` | Immutable players, current player index, property ownership, board, last roll and turn phase. Includes a standalone game-over check. |
| `GameController` | Holds the current state, coordinates rolls, turn changes and purchases, and notifies observers after successful state changes. Further rules are unfinished. |
| `Observer` | Defines `update(): Unit` for change notifications. |
| `Board` | Interface exposing `size: Int` and `getField(position: Int): Field`. |
| `Field` | Interface exposing `cost`, `rent`, `name` and `fieldType`. |
| `FieldType` | Initial enum of field categories; most category-specific actions are not implemented. |
| `ResultStatus` | Purchase outcomes: `Success`, `NotPurchasable`, `OwnerIsYou`, `AlreadyOwned` and `InsufficientFunds`. |

## Turn Execution

The turn phases are `TurnPhase.turnPhases.AwaitingRoll` and `AwaitingAction`.

```mermaid
sequenceDiagram
    participant I as ConsoleInput / GameActionPanel
    participant H as CommandHandler
    participant C as Controller
    participant D as Dice
    participant S as GameState
    participant P as GamePresenter
    participant R as StateRenderer

    I->>H: execute(Command.Roll)
    H->>C: rollDice()
    Note over C: Only in AwaitingRoll
    C->>D: roll()
    D-->>C: (3, 4)
    C->>S: movePlayer((3, 4))
    S-->>C: Updated state in AwaitingAction
    C-->>P: update()
    P->>C: getViewState()
    P->>R: render(ViewState)
    Note over R: ConsoleRenderer or the Swing renderer composition
    opt Buy current property
        I->>H: execute(Command.Buy)
        H->>C: buyProperty()
        Note over C: Validate ownership, field type and funds
        Note over C: On success, replace state and notify observers
        C-->>P: update()
        P->>R: render(ViewState)
    end
    I->>H: execute(Command.EndTurn)
    H->>C: endTurn()
    Note over C: Only in AwaitingAction
    C->>S: nextTurn(isDouble)
    S-->>C: Updated state in AwaitingRoll
    C-->>P: update()
    P->>R: render(ViewState)
```

Movement wraps using `board.size`. A double keeps the current player for another
roll; otherwise the index advances to the next player. A second roll before
ending the turn and an end-turn command before rolling are ignored.
`buyProperty()` currently has no turn-phase restriction.

## State and Identity

`Player` and `GameState` are case classes. Their operations return updated copies.
The controller stores the latest `GameState` in a private variable; input-loop
state, observer registration and configurable test dice also use mutable state.

Property ownership is represented by `propertyMap: Map[Int, Int]`:

- Key: board position.
- Value: player ID.

Player IDs must be unique and stable for ownership lookup. `monopoly.main`
assigns explicit IDs, but the model currently permits duplicate IDs and defaults
to `-1`.

`lastRoll: Option[(Int, (Int, Int))]` is `None` before the first roll. The first
integer currently stores the **index in `players`**, followed by the two dice
values. It is not a player ID, despite the source comment. The UI uses that
index to display the player who rolled, including after a turn change.

## Integration with the Board and Field Implementation

Game state and controller APIs use `Board` and `Field`, so a compatible board can
be supplied through `GameState(players = players, board = actualBoard)`.
`GameState` currently defaults to `StandardBoard`; the application entry point
uses this default. Tests also rely on the placeholder layout and prices.

## Testing and Build

Tests use ScalaTest `AnyWordSpec` and `Matchers`. View tests cover console input,
command dispatch, rendering, lifecycle cleanup, Swing action controls and menu
screens. Console tests provide input streams and capture output; `FixedDice`
makes movement deterministic.

```sh
sbt test
sbt clean coverage test coverageReport
```

The HTML coverage report is generated at
`target/scala-3.9.0/scoverage-report/index.html`.
The GitHub Actions workflow runs tests with coverage and then a SonarQube scan
on pushes to `main` and pull requests. Coverage shows executed code; it does not
guarantee that all edge cases and game rules have been tested.

## Remaining Work and Known Limitations

- Implement rent, rewards for crossing Start, field events, taxes, jail,
  vacation and the three-consecutive-doubles rule.
- Connect bankruptcy and game-over handling to gameplay. `checkGameOver` counts
  non-bankrupt players, but the controller never calls it, actions do not check
  `isGameOver`, and turn changes do not skip bankrupt players.
- Display purchase failure messages; the UI currently ignores `ResultStatus`.
- Validate player identity and state inputs, and clarify the `lastRoll` contract.
- Validate initial `FixedDice` values consistently with `setValues`.
- Add tests for these edge cases and observer notifications.
