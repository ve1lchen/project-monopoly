import configuration.DefaultConfiguration.given
import view.application.Application
import view.console.gameplay.ConsoleUI
import view.console.selection.ConsolePlayerSelection
import view.gui.gameplay.MonopolyGUI
import view.gui.selection.GUIApplication

object monopoly:

  def main(args: Array[String]): Unit =
    val application =
      Application(
        selectionUIFactories = (submit, exit) =>
          Vector(
            new GUIApplication(
              submit,
              onExit = exit
            ),
            new ConsolePlayerSelection(submit)
          ),
        gameUIs = controller =>
          Vector(
            new ConsoleUI(controller),
            MonopolyGUI(controller)
          )
      )

    application.start()
