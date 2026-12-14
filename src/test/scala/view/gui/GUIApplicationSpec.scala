package view.gui

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.ManagedLifecycle

import java.awt.{Component, Container, Window}
import javax.swing.JButton
import scala.collection.mutable.ArrayBuffer
import scala.swing.Swing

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
      val events = ArrayBuffer.empty[String]
      val mainMenu = RecordingScreen("menu", events)
      val setup = RecordingScreen("setup", events)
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
    "switch between menu and setup and invoke the exit callback" in:
      var exited = false
      val application = new GUIApplication(_ => (), () => exited = true)
      application.start()

      try
        clickVisibleButton("New Game")
        hasVisibleButton("Back") shouldBe true

        clickVisibleButton("Back")
        hasVisibleButton("New Game") shouldBe true

        clickVisibleButton("Exit")
        exited shouldBe true
      finally
        application.stop()

    "allow the default exit callback to be invoked" in:
      val application = new GUIApplication(_ => ())
      application.start()

      try
        clickVisibleButton("Exit")
        succeed
      finally
        application.stop()

  private def hasVisibleButton(text: String): Boolean =
    var found = false
    Swing.onEDTWait {
      found = visibleComponents.exists {
        case button: JButton => button.getText == text
        case _ => false
      }
    }
    found

  private def clickVisibleButton(text: String): Unit =
    Swing.onEDTWait {
      visibleComponents.collectFirst {
        case button: JButton if button.getText == text => button
      }.getOrElse(throw new AssertionError(s"No visible button named '$text'."))
        .doClick()
    }

  private def visibleComponents: Vector[Component] =
    Window.getWindows.toVector
      .filter(_.isShowing)
      .flatMap(componentsUnder)

  private def componentsUnder(component: Component): Vector[Component] =
    component +: (component match
      case container: Container => container.getComponents.toVector.flatMap(componentsUnder)
      case _ => Vector.empty
    )