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
| Runtime collaborators | `model.dice`, `model.undo`, `model.setup` | Supply dice, command history and initial players. |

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

- **Player selection:** the default GUI and console roots both use `GameSetup`. The first accepted selection terminates the selection session and launches a game. The standard setup accepts 2–4 non-blank names and creates players with starting balance 1,500, position 0 and sequential IDs.
- **Game launch:** `GameLauncher` calls `Board.Factory` with the configured `Board.Layout`, constructs initial `State` and invokes the dice, undo-history and event-handler factories. The configured controller receives those instances.
- **Shared game:** `GameSession` owns the public `Controller` provided to every gameplay root. Its UI factories create one `ConsoleUI` and one `MonopolyGUI` by default.
- **Lifecycle:** `PlayerSelection` and `GameUI` extend `Lifecycle`. `ManagedLifecycle` makes start and stop idempotent; `CompositeLifecycle` starts children in order and stops them in reverse, including cleanup after startup failure. Each gameplay root starts its presenter before its input/window child and stops that child first. The GUI's `ExclusiveScreenHost` replaces the active menu/setup screen instead of keeping both active.

### Dependency injection

| Factory / configured collaborator | Default behavior |
|---|---|
| `Application.Factory`, `SelectionUIFactory`, `GameUIFactory` | Compose the application, the selection roots and the gameplay roots. |
| `GameSetup` + `Player.Factory` | Validate setup input and construct initial players. |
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
    S->>S: move player; record roll and phase
    loop Ordered movement events
        S->>E: handle(field, state)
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
├── controller/         # Controller, Observer, ViewState; impl/
├── model/
│   ├── board/          # Board, fields, standard layout
│   ├── command/        # commands and snapshots
│   ├── data/           # Player, result status
│   ├── dice/           # random and fixed dice
│   ├── economy/        # rent strategies, context and calculations
│   ├── events/         # event contract and handlers
│   ├── setup/          # player validation and creation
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

The tests use ScalaTest and ScalaMock. Model tests cover board traversal, rent, events, bankruptcy, command snapshots and turn transitions. Controller tests cover state/history coordination and injected collaborators. UI tests cover player selection, rendering, command dispatch, lifecycle and the Swing screens; `FixedDice` makes dice outcomes deterministic.

```sh
sbt test
sbt clean coverage test coverageReport
sbt doc
sbt stryker
```

CI executes the coverage build with JDK 17 and Xvfb on pushes to `main` and pull requests, then invokes Coveralls and SonarQube scanning. Mutation testing is a separate manually triggered workflow. The [verified main build](https://github.com/ve1lchen/project-monopoly/actions/runs/50553697412) ran 414 tests successfully. These checks cover what is currently implemented, not all official Monopoly rules.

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
        SwingWindow["view.gui.impl.SwingWindow"]
    end
    subgraph GUIThemeGroup["view.gui.theme — GUITheme styling component"]
        GUITheme["«component»<br/>GUITheme companion<br/>standard theme factory"]
        GUIThemeAPI(("«interface»<br/>GUITheme<br/>public theme contract"))
        StandardGUITheme["view.gui.theme.impl.StandardGUITheme<br/>private[theme] implementation"]
    end
    subgraph ViewInfrastructureGroup["view — shared contracts and infrastructure"]
        ViewInfrastructure["«component»<br/>view"]
        Lifecycle["view.impl.ManagedLifecycle / CompositeLifecycle"]
        PresentedUI["view.impl.PresentedGameUI"]
        Composite["view.impl.CompositeRenderer"]
        Presenter["view.impl.GamePresenter / UiScheduler"]
        CommandAdapter["view.impl.ControllerCommandAdapter"]
        CommandHandlerAPI(("«interface»<br/>CommandHandler<br/>private[view]"))
        CommandAPI(("«interface»<br/>Command<br/>private[view]"))
        StateRendererAPI(("«interface»<br/>StateRenderer<br/>private[view]"))
    end

    ViewState(("«interface»<br/>controller.ViewState"))

    subgraph GameControllerGroup["controller — implementation component"]
        GameController["«component»<br/>controller.impl.GameController<br/>private[controller] implementation"]
        ObservableAPI(("«interface»<br/>Observable<br/>private[controller]"))
        ViewStateSnapshot["controller.impl.ViewStateSnapshot<br/>private[controller]"]
    end

    subgraph GameSetupGroup["model.setup"]
        GameSetup["«component»<br/>model.setup<br/>impl.DefaultGameSetup (private[setup])"]
        GameSetupAPI(("«interface»<br/>GameSetup"))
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
        TurnRules["«component»<br/>model.turn<br/>TurnState / AwaitingRollState / AwaitingActionState (private[model])"]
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
    ControllerAPI(("«interface»<br/>controller.Controller"))
    ObserverAPI(("«interface»<br/>controller.Observer"))
    EventHandlerAPI(("«interface»<br/>model.events.EventHandler"))

    Main --> App
    Main -. "imports configured defaults" .-> Configuration
    Configuration -. "application and root factories / component references" .-> App
    Configuration -. "configured EventHandler.Factory" .-> EventHandlerAPI
    Configuration -. "configured Dice.Factory" .-> DiceAPI
    Configuration -. "configured UndoHistory.Factory" .-> UndoHistoryAPI
    Configuration -. "configured GameSetup and Player.Factory" .-> GameSetupAPI
    Configuration -. "Board.Layout and Board.Factory" .-> BoardModel
    Configuration -. "configured State.Factory" .-> StateAPI
    Configuration -. "configured Controller.Factory" .-> ControllerAPI
    App --> SelectionSession
    App --> Launcher
    Launcher -. "creates per-game Dice" .-> DiceAPI
    Launcher -. "invokes configured EventHandler.Factory" .-> EventHandlerAPI
    Launcher -. "creates per-game undo history" .-> UndoHistoryAPI
    Launcher --> GameSession
    Launcher -. "creates state through State.Factory" .-> StateAPI
    Launcher -. "passes state, Dice, history, and handler to Controller.Factory" .-> ControllerAPI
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
    ConsoleSelect -. "uses" .-> GameSetupAPI
    Setup -. "uses" .-> GameSetupAPI
    GameSetupAPI -. "provided by" .-> GameSetup
    GUIApp --> ScreenHost
    ScreenHost --> Menu
    ScreenHost --> Setup
    Setup --> Names
    Menu --> SwingWindow
    Setup --> SwingWindow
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

    ConsoleUI -. "extends" .-> PresentedUI
    SwingUI -. "extends" .-> PresentedUI
    PresentedUI --> Lifecycle
    ConsoleUI --> ConsoleTree
    SwingUI --> SwingTree
    ConsoleTree --> Input
    ConsoleTree --> Presenter
    SwingTree --> SwingWindow
    SwingTree --> Presenter
    BoardPanel -. "uses" .-> GUIThemeAPI
    PlayerPanel -. "uses" .-> GUIThemeAPI
    Actions -. "uses" .-> GUIThemeAPI
    ConsoleUI --> ConsoleRenderer
    Input --> Parser
    Input -. "dispatches commands through" .-> CommandHandlerAPI
    CommandHandlerAPI -. "accepts" .-> CommandAPI
    Input -. "reads game-over status from" .-> ControllerAPI
    SwingUI --> Composite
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
    GameController --> ViewStateSnapshot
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
    Launcher -. "uses configured State.Factory" .-> StateAPI
    Launcher -. "uses Board.Factory and Board.Layout" .-> BoardModel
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
    GameSetup --> GameData

    classDef component fill:#f7f9fc,stroke:#42546a,stroke-width:1px;
    classDef interface fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
    classDef data fill:#f1f3f5,stroke:#667085,stroke-width:1px;
    class Main,App,ConsoleSelect,GUIApp,ConsoleUI,SwingUI,GuiInfrastructure,GUITheme,ViewInfrastructure,GameController,GameSetup,GameState,GameData,BoardModel,TurnRules,EventHandlers,Economy,ModelCommands,UndoManager,DiceProviders component;
    class PlayerSelectionAPI,GameUIAPI,LifecycleAPI,ControllerAPI,ObservableAPI,ObserverAPI,CommandHandlerAPI,CommandAPI,StateRendererAPI,DiceAPI,StateAPI,UndoHistoryAPI,ViewState,EventHandlerAPI,GameSetupAPI,GUIThemeAPI interface;
    class PlayerData,ResultStatusType data;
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
    style GameSetupGroup fill:#fff8e7,stroke:#b38b00,stroke-width:2px;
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

</details>
