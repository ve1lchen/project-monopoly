import controller.GameController
import model.GameState
import view.*

import scala.concurrent.ExecutionContext.Implicits.global
import scala.swing.Swing

object monopoly:

  def main(args: Array[String]): Unit =

    ConsoleSetup.start()

    Swing.onEDT {
      MainMenu.show()
    }

    PlayerSelection.result.foreach { players =>

      val controller =
        GameController(GameState(players = players))

      val ui = ConsoleUI(controller)
      ui.start()

      Swing.onEDT {
        GUISetup.close()
        MainMenu.close()

        val gui = MonopolyGUI(controller)
        gui.show()
      }
    }