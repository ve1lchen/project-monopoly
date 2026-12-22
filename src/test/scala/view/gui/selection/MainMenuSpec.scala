package view.gui.selection

import configuration.DefaultConfiguration.given
import view.gui.selection.impl.*

import org.scalamock.scalatest.MockFactory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.gui.theme.GUITheme

import java.awt.{Component, Container, Dimension, Font, Window}
import javax.swing.{JButton, JFrame, JLabel}
import scala.swing.*

class MainMenuSpec extends AnyWordSpec with Matchers with MockFactory:

  "The MainMenu" should:

    "display a New Game button" in:
      val newGameStarted = mockFunction[Unit, Unit]
      newGameStarted.expects(()).once()
      val menu = new MainMenu(() => newGameStarted(()))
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
          title.getForeground shouldBe GUITheme.standard.accent
          menu.newGameButton.background shouldBe GUITheme.standard.accent
          menu.exitButton.background shouldBe GUITheme.standard.secondary
          menu.newGameButton.peer.doClick()
        }
      finally menu.stop()

    "display an Exit button" in:
      val exited = mockFunction[Unit, Unit]
      exited.expects(()).once()
      val menu = new MainMenu(() => (), () => exited(()))
      menu.start()

      try
        Swing.onEDTWait {
          menu.exitButton.text shouldBe "Exit"
          menu.exitButton.peer.doClick()
        }
      finally menu.stop()

    "center the menu content horizontally and vertically" in:
      val menu  = new MainMenu(() => ())
      val panel = menu.menuPanel.peer
      panel.setSize(new Dimension(500, 400))
      panel.doLayout()

      val children = panel.getComponents.toVector
      val title    = children.collectFirst {
        case label: JLabel if label.getText == "MONOPOLY" => label
      }.get
      val buttons = children.collect { case button: JButton => button }

      math.abs(
        title.getX + title.getWidth / 2.0 - panel.getWidth / 2.0
      ) should be <= 1.0
      buttons.foreach: button =>
        math.abs(
          button.getX + button.getWidth / 2.0 - panel.getWidth / 2.0
        ) should be <= 1.0

      val contentTop    = title.getY
      val contentBottom = buttons.last.getY + buttons.last.getHeight
      math.abs(
        (contentTop + contentBottom) / 2.0 - panel.getHeight / 2.0
      ) should be <= 1.0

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
      finally menu.stop()

  private def frameContaining(component: Component): JFrame =
    Window.getWindows.collectFirst {
      case frame: JFrame if componentsUnder(frame).exists(_ eq component) =>
        frame
    }.get

  private def componentsUnder(component: Component): Vector[Component] =
    component +: (component match
      case container: Container =>
        container.getComponents.toVector.flatMap(componentsUnder)
      case _ => Vector.empty)
