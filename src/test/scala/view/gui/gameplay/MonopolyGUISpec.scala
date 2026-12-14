package view.gui.gameplay

import controller.GameController
import model.{GameState, Player}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import java.awt.{Dimension, Window}
import javax.swing.JFrame
import scala.swing.Swing

class MonopolyGUISpec extends AnyWordSpec with Matchers:

  "MonopolyGUI" should:
    "show the game window with its title and configured size" in:
      val gui = MonopolyGUI(
        GameController(GameState(Vector(Player("Alice", id = 0), Player("Renee", id = 1))))
      )
      gui.start()

      try
        Swing.onEDTWait {
          val frame = Window.getWindows.collectFirst {
            case window: JFrame
                if window.isShowing && window.getPreferredSize == new Dimension(1200, 800) => window
          }.get

          frame.getTitle shouldBe "Monopoly"
          frame.getMinimumSize shouldBe new Dimension(900, 650)
        }
      finally
        gui.stop()