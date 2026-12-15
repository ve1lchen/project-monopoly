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
    Main["«component»<br/>monopoly.main"]

    subgraph Application["view.application — application components"]
        App["«component»<br/>GameApplication<br/>public entry point"]
        SelectionSession["«component»<br/>PlayerSelectionSession<br/>view-internal"]
        Launcher["«component»<br/>GameLauncher<br/>view-internal"]
        GameSession["«component»<br/>GameSession<br/>view-internal"]
        ManagedSession["«component»<br/>ManagedSession<br/>view-internal"]
    end

    subgraph ConsoleSelection["view.console.selection"]
        ConsoleSelect["«component»<br/>ConsolePlayerSelection<br/>public selection root"]
    end

    subgraph GUISelection["view.gui.selection"]
        GUIApp["«component»<br/>GUIApplication<br/>public selection root"]
        ScreenHost["«component»<br/>ExclusiveScreenHost"]
        Menu["«component»<br/>MainMenu"]
        Setup["«component»<br/>GUISetup"]
        Names["«component»<br/>PlayerNamePanel"]
    end

    subgraph ConsoleGameplay["view.console.gameplay"]
        ConsoleUI["«component»<br/>ConsoleUI<br/>public gameplay root"]
        Input["«component»<br/>ConsoleInput"]
        Parser["«component»<br/>ConsoleCommandParser"]
        ConsoleRenderer["«component»<br/>ConsoleRenderer"]
    end

    subgraph GUIGameplay["view.gui.gameplay"]
        SwingUI["«component»<br/>MonopolyGUI<br/>public gameplay root"]
        BoardPanel["«component»<br/>BoardPanel"]
        PlayerPanel["«component»<br/>PlayerPanel"]
        Actions["«component»<br/>GameActionPanel"]
    end

    subgraph GUIInfrastructure["view.gui — shared GUI infrastructure"]
        SwingWindow["«component»<br/>SwingWindow"]
    end

    subgraph SharedView["view — shared contracts and infrastructure"]
        Lifecycle["«component»<br/>Lifecycle infrastructure<br/>ManagedLifecycle / CompositeLifecycle"]
        PresentedUI["«component»<br/>PresentedGameUI"]
        Composite["«component»<br/>CompositeRenderer"]
        Presenter["«component»<br/>GamePresenter"]
        CommandAdapter["«component»<br/>ControllerCommandAdapter"]
    end

    ConsoleTree["«component»<br/>ConsoleUI-owned lifecycle composite"]
    SwingTree["«component»<br/>MonopolyGUI-owned lifecycle composite"]
    ViewState["«data»<br/>ViewState snapshot"]

    subgraph ControllerComponents["controller components"]
        GameController["«component»<br/>GameController"]
    end

    subgraph ModelComponents["model logical components"]
        GameSetup["«component»<br/>GameSetup"]
        GameState["«component»<br/>GameState<br/>State implementation"]
        GameData["«component»<br/>Player and result data<br/>Player / ResultStatus"]
        StateAPI(("«interface»<br/>State"))
        BoardModel["«component»<br/>Board and field catalog<br/>Board / StandardBoard / MBoard / field variants"]
        TurnRules["«component»<br/>Turn rules<br/>TurnState / AwaitingRollState / AwaitingActionState"]
        EventHandlers["«component»<br/>Board event handling<br/>EventHandlerChain and concrete handlers"]
        Economy["«component»<br/>Money and rent calculation<br/>MoneyCalculator / RentContext / RentStrategy"]
        ModelCommands["«component»<br/>Model commands<br/>GameCommand / SnapshotCommand / roll, buy, end-turn"]
        UndoManager["«component»<br/>UndoManager"]
        DiceProviders["«component»<br/>Dice providers<br/>RandomDice / FixedDice"]
    end

    subgraph ViewRoleContracts["view — shared role contracts"]
        PlayerSelectionAPI(("«interface»<br/>PlayerSelection"))
        GameUIAPI(("«interface»<br/>GameUI"))
        LifecycleAPI(("«interface»<br/>Lifecycle"))
    end

    subgraph ViewInternalContracts["view — internal contracts"]
        CommandHandlerAPI(("«interface»<br/>CommandHandler"))
        CommandAPI(("«interface»<br/>Command"))
        StateRendererAPI(("«interface»<br/>StateRenderer"))
    end

    ControllerAPI(("«interface»<br/>Controller"))
    ObservableAPI(("«interface»<br/>Observable"))
    ObserverAPI(("«interface»<br/>Observer"))
    DiceAPI(("«interface»<br/>Dice"))

    Main --> App
    App --> SelectionSession
    App --> Launcher
    Launcher --> GameSession
    Launcher --> GameController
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
    ConsoleSelect --> GameSetup
    GUIApp --> ScreenHost
    ScreenHost --> Menu
    ScreenHost --> Setup
    Setup --> Names
    Menu --> SwingWindow
    Setup --> SwingWindow
    GUIApp --> Lifecycle
    ConsoleSelect --> Lifecycle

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
    ControllerAPI -. "notifies observers" .-> ObserverAPI
    ControllerAPI -. "extends" .-> ObservableAPI
    ControllerAPI -. "returns" .-> ViewState
    Presenter -. "requires" .-> StateRendererAPI
    StateRendererAPI -. "provided by" .-> ConsoleRenderer
    StateRendererAPI -. "provided by" .-> Composite
    StateRendererAPI -. "provided by" .-> BoardPanel
    StateRendererAPI -. "provided by" .-> PlayerPanel
    StateRendererAPI -. "provided by" .-> Actions

    GameController -. "provides" .-> ControllerAPI
    GameController --> GameData
    GameController --> ModelCommands
    GameController --> UndoManager
    GameController -. "requires" .-> DiceAPI
    DiceProviders -. "provides" .-> DiceAPI
    GameController -. "uses" .-> StateAPI
    ModelCommands -. "uses" .-> StateAPI
    Launcher -. "constructs" .-> GameState
    GameState -. "implements" .-> StateAPI
    ModelCommands --> GameData
    ModelCommands -. "requires" .-> DiceAPI
    UndoManager --> ModelCommands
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
    class Main,App,SelectionSession,Launcher,GameSession,ManagedSession,ConsoleSelect,GUIApp,ScreenHost,Menu,Setup,Names,ConsoleUI,Input,Parser,ConsoleRenderer,SwingUI,Composite,BoardPanel,PlayerPanel,Actions,Lifecycle,PresentedUI,ConsoleTree,SwingTree,SwingWindow,Presenter,CommandAdapter,GameController,GameSetup,GameState,GameData,BoardModel,TurnRules,EventHandlers,Economy,ModelCommands,UndoManager,DiceProviders component;
    class PlayerSelectionAPI,GameUIAPI,LifecycleAPI,ControllerAPI,ObservableAPI,ObserverAPI,CommandHandlerAPI,CommandAPI,StateRendererAPI,DiceAPI,StateAPI interface;
    class ViewState data;
```

Every component box uses the same `«component»` notation and styling; circular
nodes are interfaces, and the gray node is the `ViewState` data type. The four
adapter subgraphs show the selection/gameplay package boundaries; shared view
contracts and infrastructure remain in `view`, while `SwingWindow` is shared
GUI infrastructure in `view.gui`. Solid arrows show
ownership/composition or model usage, and dashed arrows show interface
dependencies, provided interfaces, or observer notifications. The model nodes
are logical component groups, with their member types named in each label; this
groups related classes without suggesting that each data class is a separately
deployable component. The component nodes represent types, so repeated ownership
of `GamePresenter` denotes one presenter instance per gameplay root, not a shared
mutable presenter. Cross-layer contracts are separate interface nodes;
the `State` contract is shown as an interface inside the model boundary, with its
current `GameState` implementation shown separately. Other model-internal
contracts are named in group labels and the inventory to keep the diagram
readable.

`view.application` is the application component package. Its public composition
entry point is `GameApplication`; `GameLauncher`, `GameSession`,
`PlayerSelectionSession`, and `ManagedSession` are implementation details scoped
to the `view` tree. `GameApplication` wires selection and gameplay roots to their
respective sessions; multiple implementations of each role can be attached at
once. `GameLauncher` constructs the concrete `GameController`, and `GameSession`
supplies its `Controller` contract to game UI factories.

The public adapter roots are `view.console.selection.ConsolePlayerSelection`,
`view.console.gameplay.ConsoleUI`, `view.gui.selection.GUIApplication`, and
`view.gui.gameplay.MonopolyGUI`. Their shared public role contracts are
`Lifecycle`, `PlayerSelection`, and `GameUI`; `ViewState` is also public because
the controller returns it. `CommandHandler`, `StateRenderer`, presenters,
renderers, and lifecycle implementations are `private[view]`, remaining
available to the console and GUI adapters without being exported as application
APIs. Console input and GUI actions dispatch all user-issued gameplay commands
through `CommandHandler` and `ControllerCommandAdapter`; presenters separately
observe the controller and render `ViewState`. `State` is the model contract for
game state, implemented currently by `GameState`, which depends on board/field,
turn-state, event, and money/rent behavior. `GameController` works with the
`State` contract while coordinating model commands, undo/redo, and dice.

`PlayerSelectionSession` and `GameSession` attach only their respective UI-role
roots and can manage multiple roots at once. Console input, parsing, and
rendering are private to `view.console.gameplay`. GUI selection collaborators
are private to `view.gui.selection`, and gameplay panels are private to
`view.gui.gameplay`. `view.gui.SwingWindow` is `private[gui]` because both
selection screens and gameplay use it, but it remains an implementation detail
of the GUI adapter. Each gameplay root owns a `CompositeLifecycle` that starts
the presenter before its input/window child and stops that child first. The GUI
screen host owns exactly one menu/setup screen. `ConsoleInput` delegates
console-key parsing to `ConsoleCommandParser` and sends shared commands through
`CommandHandler`; Swing actions dispatch those same commands through that
interface directly.

| Component / contract | Current responsibility and included parts |
|---|---|
| `view.application.GameApplication` | The only public application-package entry point; wires `PlayerSelection` and `GameUI` role roots. `monopoly.scala` supplies GUI and console implementations together. |
| `PlayerSelectionSession` / `GameSession` | View-internal application components that attach UI-role roots; the first valid selection stops selection components and starts the game flow. |
| `GameLauncher` / `ManagedSession` | View-internal application helpers; the launcher creates a `GameController` passed through the `Controller` contract, while `ManagedSession` coordinates attached lifecycles. |
| Lifecycle infrastructure | Public `Lifecycle` contract plus view-internal `ManagedLifecycle` and `CompositeLifecycle`; composites start children in order and stop them in reverse order. `PresentedGameUI` uses a composite for each gameplay root. |
| `view.gui.selection.GUIApplication` / `ExclusiveScreenHost` | Public selection root owns a screen host that stops the active menu/setup screen before starting its replacement and shuts it down with the root. |
| `view.gui.selection.MainMenu` / `GUISetup` / `PlayerNamePanel` | Package-scoped menu and setup components; the setup screen owns the editable player-name panel. Both selection front ends use `GameSetup` to validate and create players. |
| `view.console.selection.ConsolePlayerSelection` | Public `PlayerSelection` role root; reads and validates console player count and names before submitting a selection. |
| `view.console.gameplay.ConsoleUI` / `ConsoleInput` / `ConsoleCommandParser` / `ConsoleRenderer` | Public `GameUI` root owns a lifecycle composite containing the presenter and package-scoped input. Input parses keys `1`–`5`, dispatches commands, and stops on exit, EOF, or game over. |
| `CommandHandler` / `ControllerCommandAdapter` | View-internal command path from console and Swing actions into the game; the adapter maps shared view commands to `Controller` operations. |
| `view.gui.gameplay.MonopolyGUI` | Public `GameUI` root owns a lifecycle composite containing its presenter and window lifecycle. |
| `view.gui.SwingWindow` | `private[gui]` lifecycle wrapper shared by the GUI selection screens and gameplay root. |
| `CompositeRenderer` / `view.gui.gameplay.BoardPanel` / `PlayerPanel` / `GameActionPanel` | Internal Swing rendering component fans out `ViewState` to workflow-scoped board, player, and action renderers; action controls use `CommandHandler`. |
| `GamePresenter` / `ViewState` / `StateRenderer` | View-internal presenter observes controller updates, obtains the public snapshot with undo/redo availability, and renders through the internal interface; console and Swing implementations provide `StateRenderer`. |
| `Controller` / `GameController` / `Observable` / `Observer` | `GameController` provides the controller interface, executes model commands, maintains undo/redo, and notifies `GamePresenter` through the observer contract. |
| State and player model elements | `State` is the model contract for game snapshots and transitions; `GameState` is its current case-class implementation. `Player` and `ResultStatus` provide player data and purchase outcomes; transitions use the board, turn rules, event handling, and rent/money components. |
| Board and field component | `Board` and `Field` contracts, `MBoard`, `StandardBoard`, and event, property, money, and rent field variants. The board provides size, position wrapping, lookup, and event collection. |
| Turn-rules component | `TurnState`, `AwaitingRollState`, and `AwaitingActionState` decide which roll, end-turn, and undo transitions are currently allowed. |
| Board-event component | `EventHandlerChain`, `EventHandler`, `MoneyHandler`, `ChestHandler`, `ChanceHandler`, and `GoToJailHandler` process events collected while moving. |
| Money/rent component | `MoneyCalculator`, `RentContext`, `RentFunctions`, `DefaultRentFunctions`, `RentStrategy`, `StreetRentStrategy`, `StationRentStrategy`, `UtilityRentStrategy`, `RentStructure`, and `DevelopmentLevel` calculate field payments. |
| Model-command component | `GameCommand`, `SnapshotCommand`, `RollDiceCommand`, `BuyPropertyCommand`, and `EndTurnCommand` represent model actions. |
| Undo component | `UndoManager` stores model-command history and coordinates undo/redo. |
| Dice component | `Dice` is the rolling contract; `RandomDice` is the gameplay provider and `FixedDice` provides deterministic rolls. |

## Turn Execution

The turn-state implementations are `AwaitingRollState` and
`AwaitingActionState`, selected through the `TurnState` contract.

```mermaid
sequenceDiagram
    participant I as ConsoleInput / GameActionPanel
    participant H as CommandHandler / ControllerCommandAdapter
    participant C as Controller
    participant D as Dice
    participant S as State
    participant P as GamePresenter
    participant R as StateRenderer

    Note over I,C: All user-issued gameplay commands use this path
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

`State` is the model contract consumed by the controller and model commands.
`GameState` is the current case-class implementation, whose operations return
updated copies. The controller stores the latest value as `State` in a private
variable; input-loop state, observer registration and configurable test dice
also use mutable state.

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

`State` and controller APIs use `Board` and `Field`, so a compatible board can
be supplied when constructing the default implementation:
`GameState(players = players, board = actualBoard)`. `GameState` currently
defaults to `StandardBoard`; the application entry point uses this default.
Tests also rely on the placeholder layout and prices.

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
