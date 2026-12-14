package view.gui.selection

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import java.awt.{Component, Container, Dimension, Font, Window}
import javax.swing.{JFrame, JLabel}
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

          val frame = frameContaining(menu.newGameButton.peer)
          frame.getTitle shouldBe "Monopoly"
          frame.getPreferredSize shouldBe new Dimension(500, 400)
          frame.isResizable shouldBe false

          val title = componentsUnder(frame).collectFirst {
            case label: JLabel if label.getText == "MONOPOLY" => label
          }.get
          title.getFont.getSize shouldBe 40
          title.getFont.getStyle shouldBe Font.BOLD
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

    "hide its window when stopped" in:
      val menu = new MainMenu(() => ())
      menu.start()

      var frame: JFrame = null
      Swing.onEDTWait {
        frame = frameContaining(menu.newGameButton.peer)
      }
      frame.isVisible shouldBe true
      menu.stop()
      Swing.onEDTWait {
        frame.isVisible shouldBe false
      }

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

  private def frameContaining(component: Component): JFrame =
    Window.getWindows.collectFirst {
      case frame: JFrame if componentsUnder(frame).exists(_ eq component) => frame
    }.get

  private def componentsUnder(component: Component): Vector[Component] =
    component +: (component match
      case container: Container => container.getComponents.toVector.flatMap(componentsUnder)
      case _ => Vector.empty
    )
