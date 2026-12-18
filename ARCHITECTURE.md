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
    subgraph MainGroup["monopoly.main"]
        Main["«component»<br/>monopoly.main"]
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
        GameController["«component»<br/>controller.impl.GameController"]
        ObservableAPI(("«interface»<br/>Observable<br/>private[controller]"))
        ViewStateSnapshot["controller.impl.ViewStateSnapshot<br/>private[controller]"]
    end

    subgraph GameSetupGroup["model.setup"]
        GameSetup["«component»<br/>model.setup<br/>impl.DefaultGameSetup (private[setup])"]
        GameSetupAPI(("«interface»<br/>GameSetup"))
    end
    subgraph GameStateGroup["model.state"]
        GameState["«component»<br/>model.state<br/>impl.GameState"]
        StateAPI(("«interface»<br/>State"))
    end
    subgraph GameDataGroup["model.data"]
        GameData["«component»<br/>model.data"]
        PlayerData["Player / impl.GamePlayer"]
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
    ControllerAPI(("«interface»<br/>controller.Controller"))
    ObserverAPI(("«interface»<br/>controller.Observer"))
    EventHandlerAPI(("«interface»<br/>EventHandler<br/>private[model]"))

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
    App -. "creates and injects" .-> GameSetupAPI
    Main -. "injects shared GUI theme" .-> GUIThemeAPI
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
    DiceProviders -. "provides" .-> DiceAPI
    GameController -. "uses" .-> StateAPI
    ModelCommands -. "uses" .-> StateAPI
    Launcher -. "constructs" .-> GameState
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

Each yellow grouping represents a component boundary and contains the component
root together with its implementation internals; internal classes are not
presented as standalone components. `GUITheme` is also modeled as a standalone
styling component within `view.gui.theme`; its public trait is the injectable
theme contract and its companion object factory creates the `private[theme]`
`StandardGUITheme` implementation.
`SwingWindow` remains an internal helper of the shared GUI infrastructure
component. Circular nodes are interfaces, and the gray nodes are model data
types. The selection and gameplay adapter components
correspond to their package boundaries; shared view contracts and infrastructure
remain in `view`. Solid arrows show ownership/composition or model usage, and
dashed arrows show interface dependencies, provided interfaces, or observer
notifications. Component nodes generally represent package-level components;
`GUITheme` is the styling-component exception. Repeated ownership of
`GamePresenter` denotes one presenter instance per gameplay root, not a shared
mutable presenter. Public contracts remain visible at the component boundaries,
while package-internal contracts such as `StateRenderer` and `Observable` are
grouped with their owning component.

Concrete component implementations and internal helpers live in an `impl`
subpackage beneath their owning package and remain package-scoped wherever
possible. Public contracts remain in the owning package; implementation
constructors and thin forwarding factories are not exposed as component APIs.
`configuration.DefaultConfiguration` is imported by `monopoly.scala`, the
composition root, and supplies the default contextual values. Runtime roots
request only their collaborators through `using` and construct ordinary leaf
components themselves. `UndoHistoryFactory` is retained because each game
needs a fresh mutable history; `Dice` is a direct given because its default
implementation has no per-game mutable state.

`view.application` is the application component package. Its public composition
contract is `Application`; `GameApplication`, `GameLauncher`, `GameSession`,
`PlayerSelectionSession`, and `ManagedSession` are package-scoped implementation
details in `view.application.impl`. `GameApplication` wires selection and
gameplay roots to their respective sessions; multiple implementations of each
role can be attached at once. `GameLauncher` creates controllers through `Controller.apply`, which
returns the public `controller.Controller` contract while hiding the
`controller.impl.GameController` implementation. `GameSession` supplies that
contract to game UI factories. `Controller` extends
the `private[controller]` `Observable` support, which supplies observer
registration operations; `Observer` is a public contract. `GameController` is
the implementation component for state and command coordination, and creates
the private `controller.impl.ViewStateSnapshot` returned through the public
`ViewState` contract.

The public adapter roots are `view.console.selection.ConsolePlayerSelection`,
`view.console.gameplay.ConsoleUI`, `view.gui.selection.GUIApplication`, and
`view.gui.gameplay.MonopolyGUI`. Their shared public role contracts are
`Lifecycle`, `PlayerSelection`, and `GameUI`; `controller.ViewState` is also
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
the `UndoHistory` contract. State transitions and mutation helpers, the
`EventHandler` contract, and selected rent-calculation helpers are
`private[model]`; `EventHandlerChain` and the concrete event handlers are
`private[events]`. `State.movePlayer(rolled)(using eventHandler)` receives its
event handler contextually; its standard handler is provided by the
model-scoped companion default. The controller uses public state queries and
delegates gameplay changes through model commands rather than calling those
internals directly. `GameState` applies the supplied handler to each event
collected during movement; the chain returns the first handled state, and
leaves an event unchanged when no handler handles it. The standard chain
processes money, chest, chance, and go-to-jail events in that order.

`PlayerSelectionSession` and `GameSession` attach only their respective UI-role
roots and can manage multiple roots at once. Console input, parsing, and
rendering are in `view.console.gameplay.impl`. GUI selection collaborators
are in `view.gui.selection.impl`, and gameplay panels are in
`view.gui.gameplay.impl`. `view.gui.impl.SwingWindow` is `private[gui]` because both
selection screens and gameplay use it, but it remains an implementation detail
of the GUI adapter. Each gameplay root owns a `CompositeLifecycle` that starts
the presenter before its input/window child and stops that child first. The GUI
screen host owns exactly one menu/setup screen. `ConsoleInput` delegates
console-key parsing to `ConsoleCommandParser` and sends shared commands through
`CommandHandler`; Swing actions dispatch those same commands through that
interface directly.

| Component / contract | Current responsibility and included parts |
|---|---|
| `view.application.Application` / `view.application.impl.GameApplication` | Public application contract; the package-scoped implementation wires `PlayerSelection` and `GameUI` role roots. `monopoly.scala` supplies GUI and console implementations together. |
| `PlayerSelectionSession` / `GameSession` | `view.application.impl` helpers that attach UI-role roots; the first valid selection stops selection components and starts the game flow. |
| `GameLauncher` / `ManagedSession` | `view.application.impl` helpers; the launcher creates controllers through `Controller.apply`, while `ManagedSession` coordinates attached lifecycles. |
| Lifecycle infrastructure | Public `Lifecycle` contract plus `view.impl.ManagedLifecycle` and `CompositeLifecycle`; composites start children in order and stop them in reverse order. `view.impl.PresentedGameUI` uses a composite for each gameplay root. |
| `view.gui.selection.GUIApplication` / `view.gui.selection.impl.ExclusiveScreenHost` | Public selection root owns a package-scoped screen host that stops the active menu/setup screen before starting its replacement and shuts it down with the root; it passes the injected `GameSetup` and theme to the setup screen. |
| `view.gui.selection.impl.MainMenu` / `GUISetup` / `PlayerNamePanel` | Package-scoped menu and setup internals; the setup screen owns the editable player-name panel and uses injected `GameSetup` to validate and create players. |
| `view.console.selection.ConsolePlayerSelection` | Public `PlayerSelection` role root; uses injected `GameSetup` and `ConsoleSelectionReader` to validate console player counts and create players before submitting a selection. |
| `view.console.gameplay.ConsoleUI` / `view.console.gameplay.impl` | Public `GameUI` root owns a lifecycle composite containing the presenter and package-scoped input, parser, and renderer. Input parses keys `1`–`5`, dispatches commands, and stops on exit, EOF, or game over. |
| `CommandHandler` / `view.impl.ControllerCommandAdapter` | View-internal command path from console and Swing actions into the game; the adapter maps shared view commands to `Controller` operations. |
| `view.gui.gameplay.MonopolyGUI` | Public `GameUI` root owns a lifecycle composite containing its presenter and window lifecycle. |
| `view.gui.impl.SwingWindow` | `private[gui]` window lifecycle helper shared by GUI selection screens and gameplay. |
| `view.gui.theme.GUITheme` | Standalone styling component with its public contract and standard implementation at `src/main/scala/view/gui/theme/impl/StandardGUITheme.scala`; shared by selection and gameplay. `GUITheme.standard` creates the `private[theme]` implementation, and the composition root provides one theme to both `GUIApplication` and `MonopolyGUI.apply`, which pass it to their child screens and panels. |
| `view.impl.CompositeRenderer` / `view.gui.gameplay.impl` | The view-internal renderer fans out `ViewState` to board, player, and action renderers in the GUI gameplay component; action controls use `CommandHandler`. |
| `view.impl.GamePresenter` / `ViewState` / `StateRenderer` | The view-internal presenter observes the controller contract, obtains its public `ViewState` snapshot with undo/redo availability, and renders through the internal interface; console and Swing implementations provide `StateRenderer`. |
| `controller.Controller` / `controller.impl.GameController` / `controller.Observer` / `controller.ViewState` / `controller.Observable` | `Controller`, `Observer`, and `ViewState` are public contracts; `Controller.apply` creates the package-scoped `controller.impl.GameController` using contextual `Dice` and `UndoHistoryFactory` dependencies. Package-private `Observable` and `ViewStateSnapshot` are grouped with that implementation; it executes model commands, maintains state, notifies observers, and coordinates history. |
| `model.setup` | The public `GameSetup` contract validates player count and names and creates player records; `GameSetup.default` creates the package-scoped `model.setup.impl.DefaultGameSetup`, while `GameSetup.apply()` resolves the configured contextual implementation. |
| `model.state` / `model.data` | `model.state.State` is the model contract for game snapshots and public queries; `model.state.impl.GameState` is its current case-class implementation exposed through the package-level factory. State transitions and mutation helpers are `private[model]` and invoked from model commands and turn rules. `Player` is a public player-data contract created through `Player.apply`, which hides the `model.data.impl.GamePlayer` implementation; `ResultStatus` is already a closed enum contract for purchase outcomes, so it needs no additional interface layer. |
| `model.board` | `Board` and `Field` contracts, `StandardBoard`, and event, property, money, and rent field variants. `Board.apply(fields)` creates a `Board` backed by `model.board.impl.GameBoard`; the predefined board data is in `model.board.impl.StandardBoard`, exposed through the package-level `StandardBoard` value. |
| `model.turn` | The `TurnState` contract and its `private[model]` `model.turn.impl.AwaitingRollState` and `AwaitingActionState` implementations decide which roll, end-turn, and undo transitions are currently allowed. |
| `model.events` | The `private[model]` `EventHandler` contract abstracts dispatch. `State.movePlayer` receives the handler contextually; the model-scoped default is the standard `model.events.impl.EventHandlerChain` singleton. The `private[events]` chain tries handlers in order and returns the first handled state; package-scoped handlers in `model.events.impl` provide the standard behavior. |
| `model.economy` | `model.economy.impl.MoneyCalculator`, `DefaultRentFunctions`, and `RentContextCalculator` are package-internal helpers; `RentContext`, `RentFunctions`, `RentStrategy`, `StreetRentStrategy`, `StationRentStrategy`, `UtilityRentStrategy`, `RentStructure`, and `DevelopmentLevel` support field-payment calculations. |
| `model.command` | `GameCommand` is the action contract; `SnapshotCommand`, `RollDiceCommand`, `BuyPropertyCommand`, and `EndTurnCommand` are directly in `model.command` for use by the controller and other consumers. |
| `model.undo` | `UndoHistory` is the controller-facing contract; the package-scoped `model.undo.impl.UndoManager` stores model-command history and coordinates undo/redo. `UndoHistoryFactory` gives each controller a fresh history. |
| `model.dice` | The public `Dice` rolling contract is created by `Dice.apply()`, which returns package-scoped `model.dice.impl.RandomDice`. `FixedDice` is public and provides deterministic rolls for tests. The composition root supplies `Dice` directly; the controller and model commands depend on that contract, not a provider factory. |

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
    T->>S: movePlayer((3, 4))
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
board can be supplied when constructing the default implementation:
`GameState(players = players, board = actualBoard)`. `Board.apply(fields)`
creates the package-private `model.board.impl.GameBoard` implementation, while
the predefined board implementation lives in `model.board.impl.StandardBoard`
behind the package-level `StandardBoard` value. `GameState` currently defaults to `StandardBoard`; the
application entry point uses this default. Tests also rely on the placeholder
layout and prices.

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
