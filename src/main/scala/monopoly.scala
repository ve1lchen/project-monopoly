import controller.GameController
import model.{GameState, RandomDice}
import view.{ConsoleSetup, ConsoleUI, MonopolyGUI}

object monopoly:
  def main(args: Array[String]): Unit =

    val players    = ConsoleSetup.askPlayers
    val controller =
      GameController(GameState(players = players), new RandomDice)
    val ui = ConsoleUI(controller)
    val gui = new MonopolyGUI(controller)
    gui.main(args)
    ui.run()
