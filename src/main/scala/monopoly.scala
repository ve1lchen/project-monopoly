import model.setup.GameSetup
import view.application.GameApplication
import view.console.gameplay.ConsoleUI
import view.console.selection.ConsolePlayerSelection
import view.gui.gameplay.MonopolyGUI
import view.gui.selection.GUIApplication

object monopoly:

  def main(args: Array[String]): Unit =
    val gameSetup = GameSetup()

    val application =
      new GameApplication(
        selectionUIFactories = (submit, exit) =>
          Vector(
            new GUIApplication(submit, gameSetup, onExit = exit),
            new ConsolePlayerSelection(submit, gameSetup)
          ),
        gameUIs = controller =>
          Vector(
            new ConsoleUI(controller),
            MonopolyGUI(controller)
          )
      )

    application.start()
