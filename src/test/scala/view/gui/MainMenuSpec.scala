package view.gui

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.gui.MainMenu

import scala.swing.*

class MainMenuSpec extends AnyWordSpec with Matchers:

  "The MainMenu" should:

    "display a New Game button" in:
      MainMenu.show()

      Swing.onEDTWait {
        MainMenu.newGameButton.text shouldBe "New Game"
      }

      MainMenu.hide()

    "display an Exit button" in:
      MainMenu.show()

      Swing.onEDTWait {
        MainMenu.exitButton.text shouldBe "Exit"
      }

      MainMenu.hide()
