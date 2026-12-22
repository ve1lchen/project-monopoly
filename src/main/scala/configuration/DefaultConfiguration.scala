package configuration

import controller.Controller
import model.board.{Board, StandardBoard}
import model.data.Player
import model.dice.Dice
import model.events.EventHandler
import model.setup.GameSetup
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
import view.application.Application.{GameUIFactory, SelectionUIFactory}
import view.{ConsolePresenterScheduler, SwingPresenterScheduler}

/** Default composition root of the Monopoly application.
  *
  * Provides component factories, UI dependencies and runtime services through
  * Scala 3 context parameters.
  *
  * Centralizes the selection of concrete implementations while allowing
  * alternative dependencies to be supplied for testing or different application
  * configurations.
  */
object DefaultConfiguration:
  given playerFactory: Player.Factory = Player.apply

  given gameSetup(using playerFactory: Player.Factory): GameSetup =
    GameSetup.default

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

  /** Creates the player selection interfaces with shared setup dependencies and
    * the supplied lifecycle callbacks.
    */
  given selectionUIFactories(using
      gameSetup: GameSetup,
      theme: GUITheme,
      selectionReader: ConsoleSelectionReader
  ): SelectionUIFactory =
    (onPlayersSelected, onExit) =>
      Vector(
        new GUIApplication(onPlayersSelected, onExit)(using gameSetup, theme),
        new ConsolePlayerSelection(onPlayersSelected)(using
          gameSetup,
          selectionReader
        )
      )

  /** Creates the console and graphical game interfaces using the same
    * controller instance.
    */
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

  /** Provides an application factory using the configured model, controller,
    * and UI dependencies.
    */
  given applicationFactory(using
      selectionUIFactories: SelectionUIFactory,
      gameUIs: GameUIFactory,
      diceFactory: Dice.Factory,
      undoHistoryFactory: UndoHistory.Factory,
      eventHandlerFactory: EventHandler.Factory,
      boardLayout: Board.Layout,
      boardFactory: Board.Factory,
      stateFactory: State.Factory,
      controllerFactory: Controller.Factory
  ): Application.Factory = Application.apply
