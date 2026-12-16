package view.gui.selection

import model.setup.GameSetup
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.ManagedLifecycle
import view.gui.DelegatingGUITheme

import java.awt.Color
import scala.collection.mutable.ArrayBuffer
import scala.swing.{Button, MainFrame, Swing}

class GUIApplicationSpec extends AnyWordSpec with Matchers:

  private class RecordingScreen(
      name: String,
      events: ArrayBuffer[String]
  ) extends ManagedLifecycle:

    override protected def doStart(): Unit =
      events += s"$name.start"

    override protected def doStop(): Unit =
      events += s"$name.stop"

  "ExclusiveScreenHost" should:
    "stop each active screen before starting the next and stop the final screen" in:
      val events     = ArrayBuffer.empty[String]
      val mainMenu   = RecordingScreen("menu", events)
      val setup      = RecordingScreen("setup", events)
      val screenHost = ExclusiveScreenHost(() => mainMenu, () => setup)

      screenHost.start()
      screenHost.showMainMenu()
      screenHost.showSetup()
      screenHost.showMainMenu()
      screenHost.stop()

      events.toVector shouldBe Vector(
        "menu.start",
        "menu.stop",
        "setup.start",
        "setup.stop",
        "menu.start",
        "menu.stop"
      )

  "GUIApplication" should:
    "apply an injected theme to its menu, setup screen, and player-name panel" in:
      val background  = new Color(1, 2, 3)
      val surface     = new Color(4, 5, 6)
      val application = new GUIApplication(
        _ => (),
        GameSetup(),
        theme = new DelegatingGUITheme(background, surface)
      )

      application.mainMenu.menuPanel.background shouldBe background
      application.setup.mainPanel.background shouldBe background
      application.setup.playerNamePanel.component.background shouldBe surface

    "switch between menu and setup and invoke the exit callback" in:
      var exited      = false
      val application = new GUIApplication(
        _ => (),
        GameSetup(),
        () => exited = true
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
        exited shouldBe true
      finally application.stop()

    "allow the default exit callback to be invoked" in:
      val application = new GUIApplication(_ => (), GameSetup())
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
