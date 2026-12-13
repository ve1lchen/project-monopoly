package view.gui

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class GUISetupSpec extends AnyWordSpec with Matchers:

  "GUISetup" should:

    "open the player setup window" in:
      val setup = new GUISetup(_ => (), () => ())
      setup.start()
      setup.stop()

    "close the player setup window" in:
      val setup = new GUISetup(_ => (), () => ())
      setup.start()
      setup.stop()

      succeed
