import view.GameApplication
import view.console.{ConsolePlayerSelection, ConsoleUI}
import view.gui.{GUIApplication, MonopolyGUI}

object monopoly:

  def main(args: Array[String]): Unit =

    val application =
      new GameApplication(
        selectionUIFactories = submit =>
          Vector(
            new GUIApplication(submit),
            new ConsolePlayerSelection(submit)
          ),
        gameUIs = session =>
          Vector(
            new ConsoleUI(session.controller),
            new MonopolyGUI(session.controller)
          )
      )

    application.start()
    