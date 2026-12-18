package configuration

import model.dice.Dice
import model.setup.GameSetup
import model.undo.UndoHistory
import view.{ConsolePresenterScheduler, SwingPresenterScheduler}
import view.console.gameplay.ConsoleInputReader
import view.console.selection.ConsoleSelectionReader
import view.gui.theme.GUITheme

object DefaultConfiguration:
  given gameSetup: GameSetup = GameSetup.default

  given guiTheme: GUITheme = GUITheme.standard

  given dice: Dice = Dice()

  given undoHistoryFactory: Function0[UndoHistory] = () => UndoHistory()

  given consoleInputReader: ConsoleInputReader with
    override def read(): String = scala.io.StdIn.readLine(">> ")

  given consoleSelectionReader: ConsoleSelectionReader with
    override def read(prompt: String): String = scala.io.StdIn.readLine(prompt)

  given consolePresenterScheduler: ConsolePresenterScheduler =
    ConsolePresenterScheduler.default

  given swingPresenterScheduler: SwingPresenterScheduler =
    SwingPresenterScheduler.default