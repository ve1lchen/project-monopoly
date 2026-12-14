import view.application.GameApplication
import view.console.{ConsolePlayerSelection, ConsoleUI}
import view.gui.{GUIApplication, MonopolyGUI}

object monopoly:

  def main(args: Array[String]): Unit =

    val application =
      new GameApplication(
        selectionUIFactories = (submit, exit) =>
          Vector(
            new GUIApplication(submit, onExit = exit),
            new ConsolePlayerSelection(submit)
          ),
        gameUIs = controller =>
          Vector(
            new ConsoleUI(controller),
            MonopolyGUI(controller)
          )
      )

    application.start()