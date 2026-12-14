package view.gui

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import scala.swing.*

class MainMenuSpec extends AnyWordSpec with Matchers:

  "The MainMenu" should:

    "display a New Game button" in:
      var newGameStarted = false
      val menu = new MainMenu(() => newGameStarted = true)
      menu.start()

      try
        Swing.onEDTWait {
          menu.newGameButton.text shouldBe "New Game"
          menu.newGameButton.peer.doClick()
        }
        newGameStarted shouldBe true
      finally
        menu.stop()

    "display an Exit button" in:
      var exited = false
      val menu = new MainMenu(() => (), () => exited = true)
      menu.start()

      try
        Swing.onEDTWait {
          menu.exitButton.text shouldBe "Exit"
          menu.exitButton.peer.doClick()
        }
        exited shouldBe true
      finally
        menu.stop()

    "keep the default Exit callback harmless" in:
      val menu = new MainMenu(() => ())
      menu.start()

      try
        Swing.onEDTWait {
          menu.exitButton.peer.doClick()
        }

        succeed
      finally
        menu.stop()
