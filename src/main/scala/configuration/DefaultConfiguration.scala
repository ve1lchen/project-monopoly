package configuration

import controller.Controller
import controller.setup.{PlayerSetup, SelectedPlayersHandle}
import model.board.{Board, StandardBoard}
import model.data.Player
import model.dice.Dice
import model.events.EventHandler
import model.state.State
import model.undo.UndoHistory
import view.console.gameplay.ConsoleUI
import view.console.gameplay.ConsoleInputReader
import view.console.selection.ConsolePlayerSelection
import view.console.selection.ConsoleSelectionReader
import view.gui.gameplay.MonopolyGUI
import view.gui.selection.GUIApplication
import view.gui.theme.GUITheme
import view.application.Application
import view.application.Application.{
  GameFactory,
  GameUIFactory,
  SelectionUIFactory
}
import view.{ConsolePresenterScheduler, SwingPresenterScheduler}

object DefaultConfiguration:
  given playerFactory: Player.Factory = Player.apply

  given playerSetup(using playerFactory: Player.Factory): PlayerSetup =
    PlayerSetup()

  given guiTheme: GUITheme = GUITheme.standard

  given diceFactory: Dice.Factory = Dice.apply

  given undoHistoryFactory: UndoHistory.Factory = UndoHistory.apply

  given eventHandlerFactory: EventHandler.Factory = EventHandler.apply

  given consoleInputReader: ConsoleInputReader with
    override def read(): String = scala.io.StdIn.readLine(">> ")

  given consoleSelectionReader: ConsoleSelectionReader with
    override def read(prompt: String): String = scala.io.StdIn.readLine(prompt)

  given consolePresenterScheduler: ConsolePresenterScheduler =
    ConsolePresenterScheduler.default

  given swingPresenterScheduler: SwingPresenterScheduler =
    SwingPresenterScheduler.default

  given selectionUIFactories(using
      playerSetup: PlayerSetup,
      theme: GUITheme,
      selectionReader: ConsoleSelectionReader
  ): SelectionUIFactory =
    (onPlayersSelected, onExit) =>
      Vector(
        new GUIApplication(onPlayersSelected, onExit)(using playerSetup, theme),
        new ConsolePlayerSelection(onPlayersSelected)(using
          playerSetup,
          selectionReader
        )
      )

  given gameUIs(using
      inputReader: ConsoleInputReader,
      consoleScheduler: ConsolePresenterScheduler,
      theme: GUITheme,
      swingScheduler: SwingPresenterScheduler
  ): GameUIFactory = controller =>
    Vector(
      new ConsoleUI(controller)(using inputReader, consoleScheduler),
      MonopolyGUI(controller)(using theme, swingScheduler)
    )

  given boardFactory: Board.Factory = Board.apply

  given boardLayout: Board.Layout = StandardBoard.fields

  given stateFactory: State.Factory = State.apply

  given controllerFactory: Controller.Factory = Controller.apply

  given gameFactory(using
      diceFactory: Dice.Factory,
      undoHistoryFactory: UndoHistory.Factory,
      eventHandlerFactory: EventHandler.Factory,
      boardLayout: Board.Layout,
      boardFactory: Board.Factory,
      stateFactory: State.Factory,
      controllerFactory: Controller.Factory
  ): GameFactory = players =>
    val state = stateFactory(
      SelectedPlayersHandle.toModelPlayers(players),
      0,
      false,
      Map.empty,
      Map.empty,
      boardFactory(boardLayout),
      None,
      State.defaultTurnState
    )

    controllerFactory(
      state,
      diceFactory(),
      undoHistoryFactory(),
      eventHandlerFactory()
    )

  given applicationFactory(using
      selectionUIFactories: SelectionUIFactory,
      gameUIs: GameUIFactory,
      gameFactory: GameFactory
  ): Application.Factory = Application.apply
