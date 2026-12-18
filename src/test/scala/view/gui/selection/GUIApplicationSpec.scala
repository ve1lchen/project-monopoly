package view.gui.selection

import view.gui.selection.impl.*

import model.setup.GameSetup
import org.scalamock.scalatest.MockFactory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.Lifecycle
import view.gui.DelegatingGUITheme

import java.awt.Color
import scala.swing.{Button, MainFrame, Swing}

class GUIApplicationSpec extends AnyWordSpec with Matchers with MockFactory:

  "ExclusiveScreenHost" should:
    "stop each active screen before starting the next and stop the final screen" in:
      val mainMenu   = mock[Lifecycle]
      val setup      = mock[Lifecycle]
      val screenHost = ExclusiveScreenHost(() => mainMenu, () => setup)
      inSequence {
        (() => mainMenu.start()).expects().once()
        (() => mainMenu.stop()).expects().once()
        (() => setup.start()).expects().once()
        (() => setup.stop()).expects().once()
        (() => mainMenu.start()).expects().once()
        (() => mainMenu.stop()).expects().once()
      }

      screenHost.start()
      screenHost.showMainMenu()
      screenHost.showSetup()
      screenHost.showMainMenu()
      screenHost.stop()

    "apply an injected theme to its menu, setup screen, and player-name panel" in:
      val background  = new Color(1, 2, 3)
      val surface     = new Color(4, 5, 6)
      val application = new GUIApplication(
        _ => (),
        mock[GameSetup],
        theme = new DelegatingGUITheme(background, surface)
      )

      application.mainMenu.menuPanel.background shouldBe background
      application.setup.mainPanel.background shouldBe background
      application.setup.playerNamePanel.component.background shouldBe surface

    "switch between menu and setup and invoke the exit callback" in:
      val exited = mockFunction[Unit, Unit]
      exited.expects(()).once()
      val application = new GUIApplication(
        _ => (),
        mock[GameSetup],
        () => exited(())
      )
      val mainMenu = application.mainMenu
      val setup    = application.setup
      application.start()

      try
        isVisible(mainMenu.frame) shouldBe true

        click(mainMenu.newGameButton)
        isVisible(mainMenu.frame) shouldBe false
        isVisible(setup.frame) shouldBe true

        click(setup.backButton)
        isVisible(setup.frame) shouldBe false
        isVisible(mainMenu.frame) shouldBe true

        click(mainMenu.exitButton)
      finally application.stop()

    "allow the default exit callback to be invoked" in:
      val application = new GUIApplication(_ => (), mock[GameSetup])
      val mainMenu    = application.mainMenu
      application.start()

      try
        click(mainMenu.exitButton)
        succeed
      finally application.stop()

  private def click(button: Button): Unit =
    Swing.onEDTWait {
      button.peer.doClick()
    }

  private def isVisible(frame: MainFrame): Boolean =
    var visible = false
    Swing.onEDTWait {
      visible = frame.visible
    }
    visible
