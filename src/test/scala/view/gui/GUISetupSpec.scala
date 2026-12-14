package view.gui

import model.Player
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import java.awt.Window
import javax.swing.{JDialog, Timer}
import scala.swing.{BoxPanel, Swing, TextField}

class GUISetupSpec extends AnyWordSpec with Matchers:

  "GUISetup" should:

    "initialize the default fields and update them when the player count changes" in:
      val setup = new GUISetup(_ => (), () => ())

      setup.playerCount.selection.item shouldBe 2
      setup.playerNamePanel.playerNames shouldBe Vector("Player 1", "Player 2")

      setup.start()
      try
        Swing.onEDTWait {
          setup.playerCount.selection.item = 4
        }

        setup.playerNamePanel.playerNames shouldBe
          Vector("Player 1", "Player 2", "Player 3", "Player 4")
      finally
        setup.stop()

    "submit trimmed names from the selected player fields" in:
      var selected = Vector.empty[Player]
      val setup = new GUISetup(players => selected = players, () => ())
      setup.start()

      try
        Swing.onEDTWait {
          setup.playerCount.selection.item = 3
          val fields = playerFields(setup)
          fields(0).text = "  Alice  "
          fields(1).text = "Bob"
          fields(2).text = "Charlie"
          setup.startButton.peer.doClick()
        }

        selected shouldBe Vector(
          Player(name = "Alice", id = 0),
          Player(name = "Bob", id = 1),
          Player(name = "Charlie", id = 2)
        )
      finally
        setup.stop()

    "return to the previous screen when Back is clicked" in:
      var wentBack = false
      val setup = new GUISetup(_ => (), () => wentBack = true)
      setup.start()

      try
        Swing.onEDTWait {
          setup.backButton.peer.doClick()
        }

        wentBack shouldBe true
      finally
        setup.stop()

    "show validation feedback and not submit invalid names" in:
      var selected = false
      val setup = new GUISetup(_ => selected = true, () => ())
      setup.start()

      try
        Swing.onEDTWait {
          playerFields(setup).head.text = "  "

          var closer: Timer = null
          closer = new Timer(25, _ =>
            Window.getWindows.collectFirst {
              case dialog: JDialog
                  if dialog.isShowing && dialog.getTitle == "Invalid player setup" => dialog
            }.foreach: dialog =>
              dialog.dispose()
              closer.stop()
          )
          closer.start()
          setup.startButton.peer.doClick()
          closer.stop()
        }

        selected shouldBe false
      finally
        setup.stop()

  private def playerFields(setup: GUISetup): Vector[TextField] =
    setup.playerNamePanel.component.asInstanceOf[BoxPanel].contents.collect {
      case field: TextField => field
    }.toVector
