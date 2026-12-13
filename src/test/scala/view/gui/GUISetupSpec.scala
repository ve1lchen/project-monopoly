package view.gui

import org.scalatest.BeforeAndAfterEach
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.gui.GUISetup

class GUISetupSpec extends AnyWordSpec with Matchers with BeforeAndAfterEach:

  "GUISetup" should:

    "open the player setup window" in:
      GUISetup.show()

    "close the player setup window" in:
      GUISetup.show()
      GUISetup.hide()

      succeed
