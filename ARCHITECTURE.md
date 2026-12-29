# Monopoly — Architecture

[← Back to README](README.md)

This document describes the current implementation rather than an intended final design. The application is a local, turn-based game with two simultaneous front ends, one controller per game, and immutable game-state snapshots. Core game mechanics are implemented; some rules and the complete graphical end-game flow remain open.

## 1. Architecture at a glance

The project separates **composition**, **presentation**, **coordination** and **game rules**. The model does not depend on Swing or terminal input.

```mermaid
flowchart TB
    Entry["monopoly.main"] --> Config["DefaultConfiguration"]
    Config --> App["Application / GameApplication"]
    App --> Selection["PlayerSelectionSession"]
    App --> Launcher["GameLauncher"]
    Selection --> GuiSelect["GUIApplication"]
    Selection --> ConsoleSelect["ConsolePlayerSelection"]
    Launcher --> Session["GameSession"]
    Session --> Console["ConsoleUI"]
    Session --> Gui["MonopolyGUI"]
    Session --> C["Controller"]
    Console -->|CommandHandler| C
    Gui -->|CommandHandler| C
    C --> History["UndoHistory"]
    History --> Commands["GameCommand"]
    Commands --> State["State"]
    State --> Rules["Board / TurnState"]
    State --> Events["EventHandler / Economy"]
    C -. "Observer notification" .-> Console
    C -. "Observer notification" .-> Gui
```

| Layer | Key packages / contracts | Responsibility |
|---|---|---|
| Composition | `configuration`, `view.application` | Assemble replaceable dependencies, coordinate selection and start a game session. |
| Presentation | `view.console`, `view.gui`, `view` | Read user input, dispatch commands, present snapshots and manage UI lifecycles. |
| Coordination | `controller` | Hold the current state, synchronize commands, manage history and notify observers. |
| Domain model | `model.state`, `model.data`, `model.board`, `model.turn` | Represent players, ownership, board layout and turn transitions. |
| Domain behavior | `model.command`, `model.events`, `model.economy` | Execute validated actions, dispatch board effects and calculate money/rent. |
| Runtime collaborators | `model.dice`, `model.undo`, `controller.setup` | Supply dice, command history and initial-player setup. |

Public contracts generally live in their owning packages and concrete implementations in `impl` subpackages, with visibility restricted where practical. The turn-state objects in `model.turn.TurnStates.scala` and model commands are exceptions to the `impl` convention.

## 2. Composition and application lifecycle

`monopoly.main` imports the default Scala 3 `given` values and invokes `Application.Factory`. The factories in `DefaultConfiguration` determine which concrete components are used.

```mermaid
sequenceDiagram
    participant M as monopoly.main
    participant A as Application
    participant S as PlayerSelectionSession
    participant L as GameLauncher
    participant G as GameSession
    participant U as ConsoleUI and MonopolyGUI

    M->>A: applicationFactory().start()
    A->>S: attach and start player-selection roots
    S->>S: accept first completed selection
    S->>S: stop selection roots
    S->>A: submit selected players
    A->>L: launch(players)
    L->>L: create board, state, dice, history, event handler
    L->>G: create session with configured controller
    G-->>A: game session
    A->>U: create both game roots using session.controller
    A->>G: attach and start roots
```

- **Player selection:** the default GUI and console roots both use `controller.setup.PlayerSetup`. The first accepted selection terminates the selection session and launches a game. The standard setup accepts 2–4 non-blank names, creates players with starting balance 1,500, position 0 and sequential IDs, and returns them through an opaque `SelectedPlayersHandle`.
- **Game launch:** `GameLauncher` calls `Board.Factory` with the configured `Board.Layout`, constructs initial `State` and invokes the dice, undo-history and event-handler factories. The configured controller receives those instances.
- **Shared game:** `GameSession` owns the public `Controller` provided to every gameplay root. Its UI factories create one `ConsoleUI` and one `MonopolyGUI` by default.
- **Lifecycle:** `PlayerSelection` and `GameUI` extend `Lifecycle`. `ManagedLifecycle` makes start and stop idempotent; `CompositeLifecycle` starts children in order and stops them in reverse, including cleanup after startup failure. Each gameplay root starts its presenter before its input/window child and stops that child first. The GUI's `ExclusiveScreenHost` replaces the active menu/setup screen instead of keeping both active.

### Dependency injection

| Factory / configured collaborator | Default behavior |
|---|---|
| `Application.Factory`, `SelectionUIFactory`, `GameUIFactory` | Compose the application, the selection roots and the gameplay roots. |
| `PlayerSetup` + `Player.Factory` | Validate setup input and construct initial players behind an opaque selection handle. |
| `Board.Layout` + `Board.Factory` | Build a new board from the standard 40-field layout, or a supplied custom layout. |
| `State.Factory`, `Controller.Factory` | Construct the initial state and its controller. |
| `Dice.Factory`, `UndoHistory.Factory` | Produce a dice provider and a fresh command history for each game. |
| `EventHandler.Factory` | Resolve the movement-event handler for the launch; the default returns the shared standard handler chain. |
| `GUITheme` | Supply one injectable theme to the GUI selection and gameplay roots and their child components. |
| `ConsoleSelectionReader`, `ConsoleInputReader` | Abstract terminal input so tests can substitute scripted input. |
| `ConsolePresenterScheduler`, `SwingPresenterScheduler` | Schedule console rendering immediately and Swing rendering on the event-dispatch thread (EDT). |

Scala 3 contextual parameters make these dependencies replaceable without coupling the model to `DefaultConfiguration`. For example, tests can inject deterministic dice or a custom board. The configured `Player.Factory` is currently used for initial player creation, not every player replacement in the game rules.

## 3. Command flow and synchronized rendering

There are two distinct command concepts:

- `view.Command` is a view-internal representation of a user action (Roll, Buy, EndTurn, Undo, Redo).
- `model.command.GameCommand` is the model-action contract. Its concrete roll, purchase and end-turn commands operate on `State`.

Both front ends use `CommandHandler` and `ControllerCommandAdapter` to translate UI actions into controller operations. The controller does not need to know which UI issued the command.

```mermaid
sequenceDiagram
    participant UI as ConsoleInput / GameActionPanel
    participant H as ControllerCommandAdapter
    participant C as GameController
    participant U as UndoHistory
    participant M as GameCommand
    participant S as State
    participant E as EventHandler
    participant P as GamePresenters
    participant R as StateRenderers

    UI->>H: execute(Roll)
    H->>C: rollDice()
    C->>U: doStep(RollDiceCommand, state)
    U->>M: execute(state)
    M->>S: turnState.roll(state, diceRoll)
    S->>S: move player and record roll and phase
    loop Ordered movement events
        S->>E: handle(event, state)
        E-->>S: new State or None
    end
    S-->>M: updated State
    M-->>U: result + snapshots
    U-->>C: changed State
    C->>C: replace state
    C-->>P: notifyObservers()
    P->>C: getViewState()
    C-->>P: state + canUndo + canRedo
    P->>R: render(ViewState)
```

`GameController` synchronizes command execution, undo/redo and state/history reads. This serializes mutations from the terminal worker and Swing EDT. A successful state change notifies registered observers; a rejected or unchanged command does not create a new state notification.

Each gameplay root has its own `GamePresenter`. Presenters register as observers when started, remove themselves when stopped and obtain a fresh `ViewState` for rendering. In the console this is formatted by `ConsoleRenderer`. In Swing, `CompositeRenderer` forwards the same snapshot to `BoardPanel`, `PlayerPanel` and `GameActionPanel`. The GUI therefore does not maintain a separate game model.

## 4. Domain model and turn rules

`State` defines the model contract; `model.state.impl.GameState` is the case-class implementation. Internal model methods return updated copies. The controller keeps the latest state in a private variable.

| State member | Meaning |
|---|---|
| `players: Vector[Player]` | Ordered player records, including balance, position and status flags. |
| `currentPlayerIndex: Int` | Index of the active player in the vector. |
| `propertyMap: Map[Int, Int]` | Board position → owner's stable **player ID**, not player index. |
| `levels: Map[Int, DevelopmentLevel]` | Board position → house/hotel development level. |
| `board: Board` | Current board layout and field access. |
| `lastRoll: Option[(Int, (Int, Int))]` | Index of the player who rolled, plus two dice values; `None` before the first roll. |
| `turnState: TurnState` | Current roll/action phase. |
| `isGameOver: Boolean` | Set when at most one non-bankrupt player remains. |

The default setup assigns distinct IDs. Custom callers must preserve unique, stable player IDs because ownership, rent and monetary transfers use them. The `lastRoll` tuple currently stores a player index even though an existing source comment on main says PlayerID.

```mermaid
stateDiagram-v2
    [*] --> AwaitingRoll
    AwaitingRoll --> AwaitingAction: Valid roll / movement and events
    AwaitingAction --> AwaitingRoll: End turn / advance or stay on doubles
    AwaitingAction --> AwaitingAction: Buy property if permitted
    AwaitingRoll --> AwaitingRoll: Buy property if permitted by current model
```

`AwaitingRollState` accepts a roll only while the game is active and the current player is not bankrupt. `AwaitingActionState` rejects a second roll until the turn is ended. End-turn skips bankrupt players; doubles keep the same non-bankrupt player. The purchase method validates ownership, funds and game/player state, but currently does not enforce a separate turn-phase guard.

## 5. Board, events and economy

`Board` abstracts a non-empty vector of fields. Movement wraps with `Math.floorMod(position, board.size)`; the default `StandardBoard` has 40 fields, but custom layouts use the same contract.

### Event collection and dispatch

`Board.getEvents(oldPosition, distance)` returns pass events from the intervening fields, followed by an enter event on the destination when applicable. `StartField` is both an `OnPassField` and `OnEnterField`, so passing or landing on Start grants its reward. Taxes, rent and Go To Jail are enter events. Passing an owned property does not charge rent.

`GameState.movePlayer` first records the moved player and dice roll, then folds over the ordered events and calls the injected `EventHandler`. For each event, `EventHandlerChain` takes the first handler that returns a state; if none handles it, the state stays unchanged.

| Standard handler | Actual behavior |
|---|---|
| `MoneyHandler` | Credits Start rewards, debits taxes, and transfers rent from a visitor to another property owner. |
| `ChestHandler` / `ChanceHandler` | Recognize their respective fields, but currently return the unchanged state. |
| `GoToJailHandler` | Sets the player's jail flag and moves them to the configured Jail field. Subsequent jail release/turn rules are not implemented. |

### Rent and bankruptcy

Rent calculation uses the Strategy pattern:

- `StreetRentStrategy` selects a rent value from `RentStructure` using the current property's `DevelopmentLevel`.
- `StationRentStrategy` selects rent by the number of stations the owner holds.
- `UtilityRentStrategy` multiplies the dice total by a rate based on the owner's utility count.
- `RentContextCalculator` derives station and utility counts from the ownership map; `GameState` caches those contexts lazily for that snapshot. `MoneyCalculator` delegates monetary calculation to the field using `RentFunctions`.

An unavailable or unowned property, or property owned by the visitor, does not cause a rent transfer. If a visitor cannot cover rent, the creditor receives the remaining non-negative balance and the debtor's property ownership. When a player cannot pay the bank, owned properties and their development entries are cleared. Bankruptcy marks the player, updates `isGameOver` and causes later turn selection to skip them.

Development-level data exists for rent calculations; there are no build-house/hotel commands or complete property-development rules in the current front ends.

## 6. Undo and redo

`SnapshotCommand` captures the state before execution and the resulting state after execution. Redo returns the saved result instead of running the action again. This avoids repeating a monetary side effect or recalculating the original transition.

`UndoHistory` is the public controller-facing contract; `model.undo.impl.UndoManager` owns two stacks.

| Operation | History behavior |
|---|---|
| Successful undoable action | Push command onto undo stack, clear redo stack. |
| Undo | Restore the saved before state; move the command to redo stack. |
| Redo | Restore the saved after state; move the command to undo stack. |
| Failed or unchanged action | Do not record; leave history intact. |
| Successful roll | Clear both stacks; the random roll is non-undoable. |

Example: a player rolls, buys a property, then ends their turn. Undo restores the previous turn state, then undoing the purchase restores its ownership and balance. Redo restores these same outcomes. The earlier dice roll cannot be undone. A new successful action invalidates the available redo history.

## 7. Main design patterns and boundaries

| Pattern / principle | Application in this project |
|---|---|
| Model–View–Controller (MVC) | Domain logic remains in the model; the controller coordinates actions and the views present snapshots. |
| Command | `GameCommand` and `SnapshotCommand` encapsulate game actions; `UndoHistory` coordinates execution and reversal. |
| Observer | Presenters subscribe to `Controller` updates and render its latest `ViewState`. |
| State | `TurnState` dispatches valid roll/end-turn transitions to phase-specific implementations. |
| Strategy | Rent strategies implement distinct calculation rules for streets, stations and utilities. |
| Chain of Responsibility | `EventHandlerChain` dispatches a field event to the first matching handler. |
| Factory and dependency injection | Public companions, factory aliases and Scala 3 givens choose replaceable implementations. |
| Composite | UI lifecycle and rendering compositions manage related components through common interfaces. |

### Source layout

```text
src/main/scala/
├── monopoly.scala
├── configuration/      # composition root and default givens
├── controller/         # controller API and implementations
│   ├── impl/           # game controller
│   ├── setup/          # player setup and opaque selection handle
│   └── viewstate/      # view-facing state projection
├── model/
│   ├── board/          # Board, fields, standard layout
│   ├── command/        # commands and snapshots
│   ├── data/           # Player, result status
│   ├── dice/           # random and fixed dice
│   ├── economy/        # rent strategies, context and calculations
│   ├── events/         # event contract and handlers
│   ├── state/          # state contract and transitions
│   ├── turn/           # turn-state rules
│   └── undo/           # undo history contract and manager
└── view/
    ├── application/    # game composition and sessions
    ├── console/        # selection and gameplay adapters
    ├── gui/            # Swing selection, gameplay, theme and window
    └── impl/           # shared presentation and lifecycle infrastructure

src/test/scala/         # mirrors production packages
```

## 8. Testing and build

The tests use ScalaTest, ScalaMock and ArchUnit. Model tests cover board traversal, rent, events, bankruptcy, command snapshots and turn transitions. Controller tests cover state/history coordination and injected collaborators. UI tests cover player selection, rendering, command dispatch, lifecycle and the Swing screens; `FixedDice` makes dice outcomes deterministic. Architecture tests enforce MVC dependency direction, acyclic component dependencies and implementation boundaries.

```sh
sbt test
sbt clean coverage test coverageReport
sbt doc
sbt stryker
```

The build workflow (`.github/workflows/build.yml`) runs `xvfb-run -a sbt clean coverage test coverageReport` with JDK 17 on pushes to `main` and pull requests, then uploads coverage to Coveralls and runs a SonarQube scan. Mutation testing is a separate, manually triggered workflow (`.github/workflows/mutation-testing.yml`) that runs `xvfb-run -a sbt stryker`. These checks cover what is currently implemented, not all official Monopoly rules.

## Known limitations and next steps

| Area | Remaining work |
|---|---|
| Special fields | Implement Chance and Community Chest effects (handlers currently do nothing). Jail entry works; release, jail turns, three-consecutive-doubles and vacation rules are incomplete. Free Parking is eventless. |
| Property development | Integrate purchase/sale of houses and hotels and complete related rules; current model already represents development levels. |
| Game-over presentation | The model detects game over and the console renders results when its input loop finishes. Swing has no dedicated result screen or equivalent automatic shutdown path. |
| Purchase feedback | `Controller.buyProperty()` returns `ResultStatus`, but `ControllerCommandAdapter` currently discards it, so neither gameplay adapter presents the reason for a rejected purchase. |
| Contract hardening | Enforce unique player IDs and valid state inputs where appropriate; clarify the `lastRoll` index contract and validate initial `FixedDice` values like `setValues` does. Decide whether purchase should be restricted to the action phase. |
| Extensibility | Ensure the configured player factory applies to replacements if that seam is required. Add regression tests for remaining rule and integration edge cases. |

## Appendix: Detailed component diagram

<details>
<summary>Expand full component and interface diagram</summary>
</details>

This diagram preserves the package-oriented component and interface view. Yellow groups mark component boundaries, circles represent interfaces, gray nodes mark model data, solid arrows show composition or usage and dashed arrows show contract dependencies or notifications. The repeated presenter ownership refers to two instances, not one shared presenter.

```mermaid
flowchart LR
    subgraph MainGroup["monopoly.main"]
        Main["«component»<br/>monopoly.main"]
    end

    subgraph ConfigurationGroup["configuration"]
        Configuration["«component»<br/>DefaultConfiguration<br/>root and component factory defaults"]
    end

    subgraph AppGroup["view.application — application components"]
        App["«component»<br/>Application contract<br/>GameApplication implementation"]
        SelectionSession["view.application.impl.PlayerSelectionSession"]
        Launcher["view.application.impl.GameLauncher"]
        GameSession["view.application.impl.GameSession"]
        ManagedSession["view.application.impl.ManagedSession"]
    end
    subgraph ConsoleSelectGroup["view.console.selection"]
        ConsoleSelect["«component»<br/>ConsolePlayerSelection<br/>public selection root"]
    end
    subgraph GUIAppGroup["view.gui.selection"]
        GUIApp["«component»<br/>GUIApplication<br/>public selection root"]
        ScreenHost["view.gui.selection.impl.ExclusiveScreenHost"]
        Menu["view.gui.selection.impl.MainMenu"]
        Setup["view.gui.selection.impl.GUISetup"]
        Names["view.gui.selection.impl.PlayerNamePanel"]
    end
    subgraph ConsoleUIGroup["view.console.gameplay"]
        ConsoleUI["«component»<br/>ConsoleUI<br/>public gameplay root"]
        ConsoleTree["ConsoleUI-owned lifecycle composite"]
        Input["view.console.gameplay.impl.ConsoleInput"]
        Parser["view.console.gameplay.impl.ConsoleCommandParser"]
        ConsoleRenderer["view.console.gameplay.impl.ConsoleRenderer"]
    end
    subgraph SwingUIGroup["view.gui.gameplay"]
        SwingUI["«component»<br/>MonopolyGUI<br/>public gameplay root"]
        SwingTree["MonopolyGUI-owned lifecycle composite"]
        BoardPanel["view.gui.gameplay.impl.BoardPanel"]
        PlayerPanel["view.gui.gameplay.impl.PlayerPanel"]
        Actions["view.gui.gameplay.impl.GameActionPanel"]
    end
    subgraph GuiInfrastructureGroup["view.gui — shared GUI infrastructure"]
        GuiInfrastructure["«component»<br/>view.gui"]
        SwingWindowFactory(("«factory»<br/>view.gui.SwingWindow<br/>private[gui]"))
        SwingWindow["view.gui.impl.SwingWindow"]
    end
    subgraph GUIThemeGroup["view.gui.theme — GUITheme styling component"]
        GUITheme["«component»<br/>GUITheme companion<br/>standard theme factory"]
        GUIThemeAPI(("«interface»<br/>GUITheme<br/>public theme contract"))
        StandardGUITheme["view.gui.theme.impl.StandardGUITheme<br/>private[theme] implementation"]
    end
    subgraph ViewInfrastructureGroup["view — shared contracts and infrastructure"]
        ViewInfrastructure["«component»<br/>view"]
        Lifecycle["view.ManagedLifecycle / view.impl.CompositeLifecycle"]
        GamePresentation(("«factory»<br/>view.GamePresentation<br/>private[view]"))
        PresentedUI["view.impl.PresentedGameUI"]
        Composite["view.impl.CompositeRenderer"]
        Presenter["view.impl.GamePresenter / UiScheduler"]
        CommandAdapter["view.impl.ControllerCommandAdapter"]
        CommandHandlerAPI(("«interface»<br/>CommandHandler<br/>private[view]"))
        CommandAPI(("«interface»<br/>Command<br/>private[view]"))
        StateRendererAPI(("«interface»<br/>StateRenderer<br/>private[view]"))
    end

    subgraph GameControllerGroup["controller — gameplay control component"]
        ControllerAPI(("«interface»<br/>controller.Controller"))
        ObserverAPI(("«interface»<br/>controller.Observer"))
        ObservableAPI(("«interface»<br/>Observable<br/>private[controller]"))
        GameController["«component»<br/>controller.impl.GameController<br/>private[controller] implementation"]
    end
    subgraph PlayerSetupGroup["controller.setup — player setup component"]
        PlayerSetupAPI(("«interface»<br/>controller.setup.PlayerSetup"))
        SelectedPlayersAPI["«opaque data»<br/>controller.setup.SelectedPlayersHandle"]
        PlayerSetupImpl["controller.setup.impl.DefaultPlayerSetup<br/>private[setup] implementation"]
    end
    subgraph ViewStateGroup["controller.viewstate — view-state component"]
        ViewState(("«interface»<br/>controller.viewstate.ViewState"))
        ViewStateFactory(("«factory»<br/>ViewState.apply<br/>private[controller]"))
        ViewStateSnapshot["controller.viewstate.impl.ViewStateSnapshot<br/>private[viewstate] implementation"]
    end

    subgraph GameStateGroup["model.state"]
        GameState["«component»<br/>model.state<br/>impl.GameState (selected by State.apply)"]
        StateAPI(("«interface»<br/>State"))
    end
    subgraph GameDataGroup["model.data"]
        GameData["«component»<br/>model.data"]
        PlayerData["Player / impl.GamePlayer (private[data] implementation)"]
        ResultStatusType["«enumeration»<br/>ResultStatus"]
    end
    subgraph BoardModelGroup["model.board"]
        BoardModel["«component»<br/>model.board<br/>Board / impl.StandardBoard / impl.GameBoard (private[board]) / field variants"]
    end
    subgraph TurnRulesGroup["model.turn"]
        TurnRules["«component»<br/>model.turn<br/>TurnState / impl.AwaitingRollState / impl.AwaitingActionState (private[model])"]
    end
    subgraph EventHandlersGroup["model.events"]
        EventHandlers["«component»<br/>model.events<br/>impl.EventHandlerChain / standard singleton / concrete handlers"]
    end
    subgraph EconomyGroup["model.economy"]
        Economy["«component»<br/>model.economy<br/>impl.MoneyCalculator / RentContext / RentStrategy"]
    end
    subgraph ModelCommandsGroup["model.command"]
        ModelCommands["«component»<br/>model.command<br/>GameCommand / SnapshotCommand / RollDiceCommand / BuyPropertyCommand / EndTurnCommand"]
    end
    subgraph UndoManagerGroup["model.undo"]
        UndoManager["«component»<br/>model.undo<br/>impl.UndoManager"]
        UndoHistoryAPI(("«interface»<br/>UndoHistory"))
    end
    subgraph DiceProvidersGroup["model.dice"]
        DiceProviders["«component»<br/>model.dice<br/>impl.RandomDice (private[dice]) / FixedDice"]
        DiceAPI(("«interface»<br/>Dice"))
    end

    PlayerSelectionAPI(("«interface»<br/>PlayerSelection"))
    GameUIAPI(("«interface»<br/>GameUI"))
    LifecycleAPI(("«interface»<br/>Lifecycle"))
    GameFactoryAPI(("«callback»<br/>Application.GameFactory"))
    EventHandlerAPI(("«interface»<br/>model.events.EventHandler"))

    Main --> App
    Main -. "imports configured defaults" .-> Configuration
    Configuration -. "application and root factories / component references" .-> App
    Configuration -. "configured EventHandler.Factory" .-> EventHandlerAPI
    Configuration -. "configured Dice.Factory" .-> DiceAPI
    Configuration -. "configured UndoHistory.Factory" .-> UndoHistoryAPI
    Configuration -. "constructs PlayerSetup with Player.Factory" .-> PlayerSetupAPI
    Configuration -. "provides" .-> GameFactoryAPI
    Configuration -. "Board.Layout and Board.Factory" .-> BoardModel
    Configuration -. "configured State.Factory" .-> StateAPI
    Configuration -. "configured Controller.Factory" .-> ControllerAPI
    App --> SelectionSession
    App --> Launcher
    App -. "receives and forwards selection as" .-> SelectedPlayersAPI
    Launcher --> GameSession
    Launcher -. "invokes configured game factory" .-> GameFactoryAPI
    GameFactoryAPI -. "creates state through State.Factory" .-> StateAPI
    GameFactoryAPI -. "uses configured Dice.Factory" .-> DiceAPI
    GameFactoryAPI -. "creates per-game undo history" .-> UndoHistoryAPI
    GameFactoryAPI -. "invokes configured EventHandler.Factory" .-> EventHandlerAPI
    GameFactoryAPI -. "creates controller through Controller.Factory" .-> ControllerAPI
    GameFactoryAPI -. "accepts" .-> SelectedPlayersAPI
    SelectionSession -. "extends" .-> ManagedSession
    GameSession -. "extends" .-> ManagedSession
    ManagedSession -. "manages" .-> PlayerSelectionAPI
    ManagedSession -. "manages" .-> GameUIAPI

    SelectionSession -. "requires" .-> PlayerSelectionAPI
    PlayerSelectionAPI -. "extends" .-> LifecycleAPI
    GameUIAPI -. "extends" .-> LifecycleAPI
    PlayerSelectionAPI -. "provided by" .-> ConsoleSelect
    PlayerSelectionAPI -. "provided by" .-> GUIApp
    App -. "wires selection roots" .-> PlayerSelectionAPI
    Configuration -. "supplies shared GUI theme" .-> GUIThemeAPI
    Configuration -. "supplies configured reader and scheduler" .-> ConsoleUI
    Configuration -. "supplies configured scheduler" .-> SwingUI
    ConsoleSelect -. "uses" .-> PlayerSetupAPI
    Setup -. "uses" .-> PlayerSetupAPI
    PlayerSetupAPI -. "returns" .-> SelectedPlayersAPI
    PlayerSetupAPI -. "implemented by" .-> PlayerSetupImpl
    PlayerSetupImpl -. "creates" .-> PlayerData
    GUIApp --> ScreenHost
    ScreenHost --> Menu
    ScreenHost --> Setup
    Setup --> Names
    Menu -. "creates window through" .-> SwingWindowFactory
    Setup -. "creates window through" .-> SwingWindowFactory
    SwingWindowFactory --> SwingWindow
    SwingWindow --> Lifecycle
    GUIApp --> Lifecycle
    ConsoleSelect --> Lifecycle
    GUITheme -. "creates" .-> StandardGUITheme
    StandardGUITheme -. "implements" .-> GUIThemeAPI
    GUIApp -. "accepts injected theme" .-> GUIThemeAPI
    SwingUI -. "accepts injected theme" .-> GUIThemeAPI
    Menu -. "uses" .-> GUIThemeAPI
    Setup -. "uses" .-> GUIThemeAPI
    Names -. "uses" .-> GUIThemeAPI

    GameSession -. "requires" .-> GameUIAPI
    GameSession -. "requires / supplies to UI factories" .-> ControllerAPI
    GameUIAPI -. "provided by" .-> ConsoleUI
    GameUIAPI -. "provided by" .-> SwingUI
    App -. "wires gameplay roots" .-> GameUIAPI

    ConsoleUI -. "creates presentation through" .-> GamePresentation
    SwingUI -. "creates presentation through" .-> GamePresentation
    GamePresentation --> PresentedUI
    GamePresentation --> Presenter
    GamePresentation --> Composite
    PresentedUI --> Lifecycle
    ConsoleUI --> ConsoleTree
    SwingUI --> SwingTree
    ConsoleTree --> Input
    ConsoleTree --> Presenter
    SwingTree --> SwingWindowFactory
    SwingTree --> Presenter
    BoardPanel -. "uses" .-> GUIThemeAPI
    PlayerPanel -. "uses" .-> GUIThemeAPI
    Actions -. "uses" .-> GUIThemeAPI
    ConsoleUI --> ConsoleRenderer
    Input --> Parser
    Input -. "dispatches commands through" .-> CommandHandlerAPI
    CommandHandlerAPI -. "accepts" .-> CommandAPI
    Input -. "reads game-over status from" .-> ControllerAPI
    Composite --> BoardPanel
    Composite --> PlayerPanel
    Composite --> Actions
    Actions -. "dispatches commands through" .-> CommandHandlerAPI
    ConsoleUI --> CommandAdapter
    SwingUI --> CommandAdapter
    CommandAdapter -. "provides" .-> CommandHandlerAPI
    CommandAdapter -. "invokes gameplay operations on" .-> ControllerAPI

    Presenter -. "requires" .-> ControllerAPI
    Presenter -. "provides" .-> ObserverAPI
    GameController -. "notifies" .-> ObserverAPI
    ControllerAPI -. "extends" .-> ObservableAPI
    ControllerAPI -. "returns" .-> ViewState
    ControllerAPI -. "returns" .-> ResultStatusType
    GameController -. "creates view state through" .-> ViewStateFactory
    ViewStateFactory --> ViewStateSnapshot
    ViewStateSnapshot -. "implements" .-> ViewState
    Presenter -. "requires" .-> StateRendererAPI
    StateRendererAPI -. "provided by" .-> ConsoleRenderer
    StateRendererAPI -. "provided by" .-> Composite
    StateRendererAPI -. "provided by" .-> BoardPanel
    StateRendererAPI -. "provided by" .-> PlayerPanel
    StateRendererAPI -. "provided by" .-> Actions

    GameController -. "provides" .-> ControllerAPI
    GameController --> GameData
    GameController --> ModelCommands
    GameController -. "requires" .-> UndoHistoryAPI
    GameController -. "requires" .-> DiceAPI
    GameController -. "retains supplied handler" .-> EventHandlerAPI
    DiceProviders -. "provides" .-> DiceAPI
    GameController -. "uses" .-> StateAPI
    ModelCommands -. "uses" .-> StateAPI
    GameFactoryAPI -. "uses configured State.Factory" .-> StateAPI
    GameFactoryAPI -. "uses Board.Factory and Board.Layout" .-> BoardModel
    GameState -. "implements" .-> StateAPI
    EventHandlers -. "provides" .-> EventHandlerAPI
    GameState -. "uses" .-> EventHandlerAPI
    ModelCommands --> GameData
    ModelCommands -. "returns" .-> ResultStatusType
    ModelCommands -. "requires" .-> DiceAPI
    UndoManager --> ModelCommands
    UndoManager -. "provides" .-> UndoHistoryAPI
    GameData --> PlayerData
    GameData -. "publishes" .-> ResultStatusType
    GameState --> GameData
    GameState --> BoardModel
    GameState --> TurnRules
    GameState --> EventHandlers
    GameState --> Economy
    BoardModel --> Economy

    classDef component fill:#f7f9fc,stroke:#42546a,stroke-width:1px;
    classDef interface fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    classDef data fill:#f1f3f5,stroke:#667085,stroke-width:1px;
    class Main,App,ConsoleSelect,GUIApp,ConsoleUI,SwingUI,GuiInfrastructure,GUITheme,ViewInfrastructure,GameController,PlayerSetupImpl,ViewStateFactory,ViewStateSnapshot,GameState,GameData,BoardModel,TurnRules,EventHandlers,Economy,ModelCommands,UndoManager,DiceProviders component;
    class PlayerSelectionAPI,GameUIAPI,LifecycleAPI,ControllerAPI,PlayerSetupAPI,GameFactoryAPI,ObservableAPI,ObserverAPI,CommandHandlerAPI,CommandAPI,StateRendererAPI,DiceAPI,StateAPI,UndoHistoryAPI,ViewState,EventHandlerAPI,GUIThemeAPI interface;
    class SelectedPlayersAPI,PlayerData,ResultStatusType data;
    style MainGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style AppGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style ConsoleSelectGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style GUIAppGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style ConsoleUIGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style SwingUIGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style GuiInfrastructureGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style GUIThemeGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style ViewInfrastructureGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style GameControllerGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style PlayerSetupGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style ViewStateGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style GameStateGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style GameDataGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style BoardModelGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style TurnRulesGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style EventHandlersGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style EconomyGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style ModelCommandsGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style UndoManagerGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    style DiceProvidersGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
```

Each yellow grouping represents a component boundary and contains the component
root together with its implementation internals; internal classes are not
presented as standalone components. Rounded nodes show interfaces and
callbacks, while gray nodes show data types, including the opaque selection
handle. `GUITheme` is also modeled as a standalone styling component within
`view.gui.theme`; its public trait is the injectable
theme contract and its companion object factory creates the `private[theme]`
`StandardGUITheme` implementation.
`view.gui.SwingWindow` is the package-level factory for the internal
`view.gui.impl.SwingWindow`. Gameplay roots use the `view.GamePresentation`
factory to assemble their internal presenter, renderer composition, and
lifecycle. The selection and gameplay adapter components
correspond to their package boundaries; shared view contracts and infrastructure
remain in `view`. Solid arrows show ownership/composition or model usage, and
dashed arrows show interface dependencies, provided interfaces, or observer
notifications. Component nodes generally represent package-level components;
`GUITheme` is the styling-component exception. Repeated ownership of
`GamePresenter` denotes one presenter instance per gameplay root, not a shared
mutable presenter. Public contracts remain visible at the component boundaries,
while package-internal contracts such as `StateRenderer` and `Observable` are
grouped with their owning component.

The Controller layer has three package components: `controller` owns gameplay
coordination and observer registration, `controller.setup` validates and
creates initial players behind an opaque selection handle, and
`controller.viewstate` projects model state into the view-facing snapshot.
Each keeps its implementation in its own `impl` subpackage and constructs it
through the component factory.

The source dependency direction is strict MVC: View may depend on Controller,
and Controller may depend on Model; neither Model nor Controller depends on
View, and View has no direct Model dependencies. Selection uses the controller
`controller.setup.PlayerSetup` contract and opaque
`controller.setup.SelectedPlayersHandle`; the application
composition callback translates that handle into model players when creating a
game.

Concrete component implementations live in an `impl` subpackage beneath their
owning package and remain package-scoped wherever possible. Shared
package-internal infrastructure such as `view.ManagedLifecycle` stays at the
component root, and cross-package access to shared implementation classes goes
through package-level factories. Public contracts remain in their owning
packages, and companion objects such as `Controller`, `State`, `Board`, and
`Player` keep responsibility for constructing their implementations.
`DefaultConfiguration` is imported by
`monopoly.scala`, supplies the selection/gameplay root factories and existing
collaborator defaults, and provides replaceable callback defaults for those
public component factories. Its `Application.Factory` assembles the configured
roots and runtime dependencies, and `monopoly.scala` invokes that factory to
start the application. The default selection roots use the
`controller.setup.PlayerSetup` contract, whose implementation validates names
and creates model players through the configured `Player.Factory`, then returns
an opaque `controller.setup.SelectedPlayersHandle`; this keeps model player
types out of View.
application-level local givens can substitute alternatives without exposing
implementation classes or making lower-level model packages depend on
configuration.
The default selection-root order is `GUIApplication`, then
`ConsolePlayerSelection`; gameplay-root order is `ConsoleUI`, then
`MonopolyGUI`.
`Application.SelectionUIFactory` and `Application.GameUIFactory` name the two
root callback contracts. The configured gameplay factory resolves
`ConsoleInputReader`, `ConsolePresenterScheduler`, `GUITheme`, and
`SwingPresenterScheduler` contextually and passes them to the console and GUI
roots, so application-level overrides reach both implementations.
`UndoHistory.Factory` creates a fresh mutable history for each game, and
`Dice.Factory` creates a fresh `Dice` for each game launch; the default factory
delegates to `Dice.apply`. `EventHandler.Factory` is evaluated during game
startup, and the resulting `EventHandler` instance is passed to the controller
for roll processing. The standard factory returns the model event component's
shared chain singleton. Every `Controller.apply` construction path requires an
explicit `EventHandler` rather than selecting one implicitly.

`view.application` is the application component package. Its public composition
contract is `Application`; `GameApplication`, `GameLauncher`, `GameSession`,
`PlayerSelectionSession`, and `ManagedSession` are package-scoped implementation
details in `view.application.impl`. `GameApplication` wires selection and
gameplay roots to their respective sessions; multiple implementations of each
role can be attached at once. `GameLauncher` passes opaque selected-player data
to the configured `GameFactory`; that composition callback converts the
selection to model players, uses the configured `State`, `Board`, and
`Controller` factories, uses the configured board layout (defaulting to
`StandardBoard.fields`) independently of `Board.Factory`, and invokes the
Dice, undo-history, and event-handler factories for each launch.
`GameSession` supplies the public
controller contract to game UI factories. `Controller` extends
the `private[controller]` `Observable` support, which supplies observer
registration operations; `Observer` is a public contract. `GameController` is
the implementation component for state and command coordination. It obtains
the view-facing projection through the `controller.viewstate.ViewState` factory;
that component maps model state and creates its private snapshot implementation.

The public adapter roots are `view.console.selection.ConsolePlayerSelection`,
`view.console.gameplay.ConsoleUI`, `view.gui.selection.GUIApplication`, and
`view.gui.gameplay.MonopolyGUI`. Their shared public role contracts are
`Lifecycle`, `PlayerSelection`, and `GameUI`; `controller.viewstate.ViewState` is also
public because the controller returns it. `Command`, `CommandHandler`,
`StateRenderer`, presenters, renderers, and lifecycle implementations are
view-internal, remaining available to the console and GUI adapters without
being exported as application APIs. Console input and GUI actions dispatch all
user-issued gameplay commands through `CommandHandler` and the internal
`view.impl.ControllerCommandAdapter`; presenters separately observe the
controller and render the `ViewState` contract. `State` is the model
contract for game state, implemented currently by `model.state.impl.GameState`, which depends on board/field,
turn-state, event, and money/rent behavior. `GameController` works with the
`State` contract while coordinating model commands, undo/redo, and dice through
the `UndoHistory` contract. State transitions and mutation helpers and selected
rent-calculation helpers are `private[model]`; the public `EventHandler`
contract exposes a factory seam, while `EventHandlerChain` and the concrete
event handlers are `private[events]`. The configured `GameFactory` evaluates
the `EventHandler.Factory` during game startup and passes the resulting
instance to the controller; roll processing uses that handler through
`State.movePlayer(rolled)(using eventHandler)`. The default factory selects the
model-scoped standard chain.
`GameState` and the standard jail handler use
`Player.apply` directly for replacement players; the configured `Player.Factory`
is currently used by `controller.setup.PlayerSetup` for initial players. The controller uses public state queries
and delegates gameplay changes through model commands rather than calling those
internals directly. `GameState` applies the supplied handler to each event
collected during movement; the chain returns the first handled state, and
leaves an event unchanged when no handler handles it. The standard chain
processes money, chest, chance, and go-to-jail events in that order.

`PlayerSelectionSession` and `GameSession` attach only their respective UI-role
roots and can manage multiple roots at once. Console input, parsing, and
rendering are in `view.console.gameplay.impl`. GUI selection collaborators
are in `view.gui.selection.impl`, and gameplay panels are in
`view.gui.gameplay.impl`. `view.gui.SwingWindow` is the package-level factory
for the shared `private[gui]` window helper. Gameplay roots use
`view.GamePresentation` to assemble the presenter, renderer composition, and
lifecycle, starting the presenter before their input/window child. The GUI
screen host owns exactly one menu/setup screen. `ConsoleInput` delegates
console-key parsing to `ConsoleCommandParser` and sends shared commands through
`CommandHandler`; Swing actions dispatch those same commands through that
interface directly.

| Component / contract | Current responsibility and included parts |
|---|---|
| `view.application.Application` / `view.application.impl.GameApplication` | Public application contract and `Application.Factory`; `Application.SelectionUIFactory` and `Application.GameUIFactory` name its root callbacks. The package-scoped implementation wires `PlayerSelection` and `GameUI` roots, with gameplay collaborators resolved contextually by the configured factory. `DefaultConfiguration` assembles the configured application, and `monopoly.scala` starts it. |
| `PlayerSelectionSession` / `GameSession` | `view.application.impl` helpers that attach UI-role roots; the first valid selection stops selection components and starts the game flow. |
| `GameLauncher` / `ManagedSession` | `view.application.impl` helpers; the launcher passes opaque selected-player data to the configured `GameFactory`, which assembles a controller from configured board-layout data and `Board`, `State`, `Controller`, Dice, undo-history, and EventHandler factories. The default EventHandler factory returns a shared singleton. `ManagedSession` coordinates attached lifecycles. |
| Lifecycle infrastructure | Public `Lifecycle` contract and package-internal `view.ManagedLifecycle`; `view.impl.CompositeLifecycle` starts children in order and stops them in reverse order. The `view.GamePresentation` factory assembles `view.impl.PresentedGameUI`, the presenter, and renderer composite for each gameplay root. |
| `view.gui.selection.GUIApplication` / `view.gui.selection.impl.ExclusiveScreenHost` | Public selection root owns a package-scoped screen host that stops the active menu/setup screen before starting its replacement and shuts it down with the root; it passes the injected `controller.setup.PlayerSetup` contract and theme to the setup screen. |
| `view.gui.selection.impl.MainMenu` / `GUISetup` / `PlayerNamePanel` | Package-scoped menu and setup internals; the setup screen owns the editable player-name panel and uses injected `controller.setup.PlayerSetup` to validate and create opaque selected-player data. |
| `view.console.selection.ConsolePlayerSelection` | Public `PlayerSelection` role root; uses injected `controller.setup.PlayerSetup` and `ConsoleSelectionReader` to validate console player counts and create opaque selected-player data before submitting a selection. |
| `view.console.gameplay.ConsoleUI` / `view.console.gameplay.impl` | Public `GameUI` root delegates presenter, renderer composition, and lifecycle assembly to `view.GamePresentation`; it owns package-scoped input, parser, and renderer components. Input parses keys `1`–`5`, dispatches commands, and stops on exit, EOF, or game over. |
| `CommandHandler` / `view.impl.ControllerCommandAdapter` | View-internal command path from console and Swing actions into the game; the adapter maps shared view commands to `Controller` operations. |
| `view.gui.gameplay.MonopolyGUI` | Public `GameUI` root delegates presenter, renderer composition, and lifecycle assembly to `view.GamePresentation`; it obtains the window lifecycle through `view.gui.SwingWindow`. |
| `view.gui.SwingWindow` / `view.gui.impl.SwingWindow` | The package-level factory constructs the `private[gui]` window lifecycle helper shared by GUI selection screens and gameplay. |
| `view.gui.theme.GUITheme` | Standalone styling component with its public contract and standard implementation at `src/main/scala/view/gui/theme/impl/StandardGUITheme.scala`; shared by selection and gameplay. `GUITheme.standard` creates the `private[theme]` implementation, and the composition root provides one theme to both `GUIApplication` and `MonopolyGUI.apply`, which pass it to their child screens and panels. |
| `view.impl.CompositeRenderer` / `view.gui.gameplay.impl` | The view-internal renderer fans out `ViewState` to board, player, and action renderers in the GUI gameplay component; action controls use `CommandHandler`. |
| `view.impl.GamePresenter` / `controller.viewstate.ViewState` / `StateRenderer` | The view-internal presenter observes the controller contract, obtains its public view-state snapshot with undo/redo availability, and renders through the internal interface; console and Swing implementations provide `StateRenderer`. |
| `configuration.DefaultConfiguration` | Composition root for existing collaborator defaults, selection/gameplay roots, `Application.Factory`, the `Application.GameFactory` callback, and the `controller.setup.PlayerSetup` component. It provides replaceable factory callbacks for `Player`, `Board`, `State`, `Controller`, and `EventHandler`, plus the replaceable `Board.Layout` (defaulting to `StandardBoard.fields`); application-level local givens may replace these choices. |
| `controller` / `controller.impl.GameController` / `controller.Observer` / `controller.Observable` | Gameplay coordination component. `Controller` and `Observer` are public contracts; `Controller.apply` constructs package-scoped `GameController` with its launch's Dice, fresh undo history, and EventHandler instance. Package-private `Observable` provides observer registration; `GameController` executes model commands, maintains state, notifies observers, and coordinates history. |
| `controller.setup.PlayerSetup` / `controller.setup.SelectedPlayersHandle` | Player-selection component used by View; `controller.setup.impl.DefaultPlayerSetup` validates player count and names, creates model players through the configured `Player.Factory`, and wraps them in an opaque selection contract so View does not depend on Model. |
| `controller.viewstate.ViewState` | View-state component that projects the model `State` into a public view-facing snapshot; its controller-scoped factory creates the package-scoped `controller.viewstate.impl.ViewStateSnapshot`. |
| `model.state` / `model.data` | `model.state.State` is the model contract for game snapshots and public queries; `State.apply` constructs `model.state.impl.GameState`, whose internal player replacements use the standard `Player` companion. State transitions and mutation helpers are `private[model]` and invoked from model commands and turn rules. `Player` is a public player-data contract; `Player.apply` constructs package-scoped `model.data.impl.GamePlayer`. `ResultStatus` remains a closed enum contract for purchase outcomes. |
| `model.board` | `Board` and `Field` contracts, the `Board.Layout` field-data type, `StandardBoard`, and event, property, money, and rent field variants. `Board.apply` constructs package-scoped `model.board.impl.GameBoard`; predefined field data remains in `model.board.impl.StandardBoard`, exposed through the package-level `StandardBoard` value and selected by default configuration. |
| `model.turn` | The `TurnState` contract and its `private[model]` `model.turn.impl.AwaitingRollState` and `AwaitingActionState` implementations decide which roll, end-turn, and undo transitions are currently allowed. |
| `model.events` | The public `EventHandler` contract abstracts dispatch and exposes `EventHandler.Factory`; `DefaultConfiguration` supplies the replaceable factory, which the configured `GameFactory` evaluates once during game startup and passes as an instance to the controller for rolls. Its default selects the standard `model.events.impl.EventHandlerChain` singleton, while the chain and concrete handlers remain `private[events]`. The chain tries handlers in order and returns the first handled state; the jail handler creates replacement players directly through `Player.apply`. |
| `model.economy` | `model.economy.impl.MoneyCalculator`, `DefaultRentFunctions`, and `RentContextCalculator` are package-internal helpers; `RentContext`, `RentFunctions`, `RentStrategy`, `StreetRentStrategy`, `StationRentStrategy`, `UtilityRentStrategy`, `RentStructure`, and `DevelopmentLevel` support field-payment calculations. |
| `model.command` | `GameCommand` is the action contract; `SnapshotCommand`, `RollDiceCommand`, `BuyPropertyCommand`, and `EndTurnCommand` are directly in `model.command` for use by the controller and other consumers. |
| `model.undo` | `UndoHistory` is the controller-facing contract; the package-scoped `model.undo.impl.UndoManager` stores model-command history and coordinates undo/redo. `UndoHistory.Factory` gives each controller a fresh history. |
| `model.dice` | The public `Dice` rolling contract is created by `Dice.apply()`, which returns package-scoped `model.dice.impl.RandomDice`; `Dice.Factory` delegates to this companion by default and creates one instance per game launch. `FixedDice` is public and provides deterministic rolls for tests. Controllers and model commands receive a `Dice` instance, not the factory. |

## Turn Execution

The package-private turn-state implementations are `AwaitingRollState` and
`AwaitingActionState`, selected through the `TurnState` contract.

```mermaid
sequenceDiagram
    participant I as ConsoleInput / GameActionPanel
    participant H as CommandHandler / ControllerCommandAdapter
    participant C as Controller
    participant U as UndoManager
    participant M as Model command
    participant T as TurnState
    participant D as Dice
    participant S as State
    participant E as EventHandler
    participant P as GamePresenter
    participant R as StateRenderer

    Note over I,C: All user-issued gameplay commands use this path
    I->>H: execute(Command.Roll)
    H->>C: rollDice()
    Note over M,T: Roll is accepted only in AwaitingRoll
    C->>U: doStep(RollDiceCommand, state)
    U->>M: perform(state)
    M->>D: roll()
    D-->>M: (3, 4)
    M->>T: roll(state, diceRoll)
    T->>S: movePlayer((3, 4))(using E)
    loop For each event collected during movement
        S->>E: handle(event, state)
        E-->>S: updated state or no handler
    end
    S-->>T: Updated state in AwaitingAction
    T-->>M: Updated state
    M-->>U: Updated state
    U-->>C: Updated state
    C-->>P: update()
    P->>C: getViewState()
    P->>R: render(ViewState)
    Note over R: ConsoleRenderer or the Swing renderer composition
    opt Buy current property
        I->>H: execute(Command.Buy)
        H->>C: buyProperty()
        C->>U: doStep(BuyPropertyCommand, state)
        U->>M: perform(state)
        Note over M,S: Validate ownership, field type and funds
        M->>S: buyProperty()
        S-->>M: Updated state or failure status
        M-->>U: Updated state or no change
        U-->>C: Updated state or no change
        Note over C: On success, replace state and notify observers
        C-->>P: update()
        P->>R: render(ViewState)
    end
    I->>H: execute(Command.EndTurn)
    H->>C: endTurn()
    Note over M,T: End-turn is accepted only in AwaitingAction
    C->>U: doStep(EndTurnCommand, state)
    U->>M: perform(state)
    M->>T: endTurn(state)
    T->>S: nextTurn(isDouble)
    S-->>T: Updated state in AwaitingRoll
    T-->>M: Updated state
    M-->>U: Updated state
    U-->>C: Updated state
    C-->>P: update()
    P->>R: render(ViewState)
```

Movement wraps using `board.size`. A double keeps the current player for another
roll; otherwise the index advances to the next player. A second roll before
ending the turn and an end-turn command before rolling are ignored.
`buyProperty()` currently has no turn-phase restriction.

## State and Identity

`State` is the model contract consumed by the controller and model commands.
`GameState` is the current case-class implementation, whose operations return
updated copies. State transitions and mutation helpers are `private[model]` and
are called from model commands and turn rules; the controller stores the latest
value as `State` in a private variable and changes it by executing commands.
Input-loop state, observer registration and configurable test dice also use
mutable state.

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

`State` and controller APIs use the `Board` and `Field` contracts, so a custom
board can be supplied through the public factories:
`val actualBoard = Board(fields)` followed by
`State(players = players, board = actualBoard)`. `Board.apply(fields)` creates
the package-private `model.board.impl.GameBoard` implementation, while
the predefined board implementation lives in `model.board.impl.StandardBoard`
behind the package-level `StandardBoard` value. `State.apply` defaults to
`StandardBoard`; application startup instead uses `Board.Factory` with the
configured layout, which defaults to `StandardBoard.fields`. Tests also rely on
the placeholder layout and prices.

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

- Complete Chance and Community Chest effects, full jail/vacation rules, and the
  three-consecutive-doubles rule. Rent, Start rewards, taxes, and Go To Jail
  movement are handled; the Chance and Community Chest handlers are currently
  no-ops, and the jail handler moves the player to Jail and sets `inJail` but
  implements no further jail rules.
- Complete the game-over UI flow. Bankruptcy updates `isGameOver` and turn
  changes skip bankrupt players; the console reports results, but the Swing
  gameplay root has no equivalent result or shutdown path.
- Display purchase failure messages; the UI currently ignores `ResultStatus`.
- Validate player identity and state inputs, and clarify the `lastRoll` contract.
- Validate initial `FixedDice` values consistently with `setValues`.
- Add tests for these edge cases and observer notifications.
