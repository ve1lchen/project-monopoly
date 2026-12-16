import model.setup.GameSetup
import view.application.GameApplication
import view.console.gameplay.ConsoleUI
import view.console.selection.ConsolePlayerSelection
import view.gui.gameplay.MonopolyGUI
import view.gui.selection.GUIApplication
import view.gui.theme.GUITheme

object monopoly:

  def main(args: Array[String]): Unit =
    val gameSetup          = GameSetup()
    val guiTheme: GUITheme = GUITheme.standard

    val application =
      new GameApplication(
        selectionUIFactories = (submit, exit) =>
          Vector(
            new GUIApplication(
              submit,
              gameSetup,
              onExit = exit,
              theme = guiTheme
            ),
            new ConsolePlayerSelection(submit, gameSetup)
          ),
        gameUIs = controller =>
          Vector(
            new ConsoleUI(controller),
            MonopolyGUI(controller, guiTheme)
          )
      )

    application.start()
