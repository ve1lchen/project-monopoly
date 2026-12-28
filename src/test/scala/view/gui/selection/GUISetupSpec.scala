package view.gui.selection

import configuration.DefaultConfiguration.given
import controller.setup.{PlayerSetup, SelectedPlayersHandle}
import view.gui.selection.impl.*

import model.data.Player
import org.scalamock.scalatest.MockFactory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.gui.theme.GUITheme

import java.awt.{Component, Container, Dimension, Window}
import javax.swing.{JDialog, JFrame, JLabel, Timer}
import scala.swing.{BoxPanel, Swing, TextField}

class GUISetupSpec extends AnyWordSpec with Matchers with MockFactory:
  private val playerSetup = PlayerSetup()

  private def newSetup(
      onPlayersSelected: Vector[Player] => Unit,
      onBack: () => Unit,
      setup: PlayerSetup = playerSetup
  ): GUISetup =
    new GUISetup(
      players =>
        onPlayersSelected(SelectedPlayersHandle.toModelPlayers(players)),
      onBack
    )(using setup, GUITheme.standard)

  "GUISetup" should:

    "configure the player choices, labels, and setup window" in:
      val setup = newSetup(_ => (), () => ())
      setup.start()

      try
        Swing.onEDTWait {
          val frame = frameContaining(setup.playerCount.peer)
          frame.getTitle shouldBe "Monopoly - Player Setup"
          frame.getPreferredSize shouldBe new Dimension(500, 450)
          frame.isResizable shouldBe false
          setup.startButton.text shouldBe "Start Game"
          setup.backButton.text shouldBe "Back"

          val choices = (0 until setup.playerCount.peer.getItemCount)
            .map(setup.playerCount.peer.getItemAt)
          choices shouldBe Seq(2, 3, 4)

          val labels = componentsUnder(frame).collect { case label: JLabel =>
            label
          }
          val title = labels.find(_.getText == "PLAYER SETUP").get
          title.getFont.isBold shouldBe true
          title.getFont.getSize shouldBe 30
          title.getForeground shouldBe GUITheme.standard.accent
          componentsUnder(frame).exists(
            _.getBackground == GUITheme.standard.background
          ) shouldBe true
          setup.playerNamePanel.component.background shouldBe GUITheme.standard.surface
          setup.startButton.background shouldBe GUITheme.standard.accent
          setup.backButton.background shouldBe GUITheme.standard.secondary
          setup.playerCount.background shouldBe java.awt.Color.WHITE
          labels.map(_.getText) should contain("Number of players:")
        }
      finally
        setup.stop()

    "keep the player-count selector fixed beside its label and center the setup buttons" in:
      val setup = newSetup(_ => (), () => ())
      val panel = setup.mainPanel.peer
      panel.setSize(new Dimension(500, 450))
      panel.doLayout()
      setup.playerCountRow.peer.doLayout()

      val selectorSize = setup.playerCount.peer.getPreferredSize
      Vector(2, 3, 4).foreach { count =>
        setup.playerCount.selection.item = count
        panel.doLayout()
        setup.playerCountRow.peer.doLayout()
        setup.playerCount.peer.getPreferredSize shouldBe selectorSize
        setup.playerCount.peer.getWidth shouldBe selectorSize.width
      }

      setup.playerCountLabel.peer.getX + setup.playerCountLabel.peer.getWidth should be <= setup.playerCount.peer.getX

      Vector(setup.startButton, setup.backButton).foreach { button =>
        math.abs(
          button.peer.getX + button.peer.getWidth / 2.0 - panel.getWidth / 2.0
        ) should be <= 1.0
      }

      setup.playerNamePanel.setPlayerCount(4)
      Vector(450, 520).foreach { height =>
        panel.setSize(new Dimension(500, height))
        panel.doLayout()
        setup.backButton.peer.getY + setup.backButton.peer.getHeight shouldBe
          panel.getHeight - panel.getInsets.bottom
        setup.startButton.peer.getY should be < setup.backButton.peer.getY
      }

    "initialize the default fields and update them when the player count changes" in:
      val setup = newSetup(_ => (), () => ())

      setup.playerCount.selection.item shouldBe 2
      setup.playerNamePanel.playerNames shouldBe Vector("Player 1", "Player 2")

      setup.start()
      try
        Swing.onEDTWait {
          setup.playerCount.selection.item = 4
        }

        setup.playerNamePanel.playerNames shouldBe
          Vector("Player 1", "Player 2", "Player 3", "Player 4")
      finally setup.stop()

    "submit trimmed names from the selected player fields" in:
      val expectedNames   = Vector("Alice", "Bob", "Charlie")
      val expectedPlayers = expectedNames.zipWithIndex.map { case (name, id) =>
        Player(name = name, id = id)
      }
      val injectedPlayerSetup = mock[PlayerSetup]
      injectedPlayerSetup.createPlayers
        .expects(expectedNames)
        .returning(
          Right(SelectedPlayersHandle.fromModelPlayers(expectedPlayers))
        )
        .once()
      val selected = mockFunction[Vector[Player], Unit]
      selected.expects(expectedPlayers).once()

      val setup = newSetup(
        selected,
        () => (),
        injectedPlayerSetup
      )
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

      finally setup.stop()

    "return to the previous screen when Back is clicked" in:
      val wentBack = mockFunction[Unit, Unit]
      wentBack.expects(()).once()
      val setup = newSetup(_ => (), () => wentBack(()))
      setup.start()

      try
        Swing.onEDTWait {
          setup.backButton.peer.doClick()
        }
      finally setup.stop()

    "show validation feedback and not submit invalid names" in:
      val invalidSetup = mock[PlayerSetup]
      invalidSetup.createPlayers
        .expects(Vector("", "Player 2"))
        .returning(Left("Player names must not be empty."))
        .once()
      val selected = mockFunction[Vector[Player], Unit]
      selected.expects(*).never()
      val setup = newSetup(selected, () => (), invalidSetup)
      setup.start()

      try
        Swing.onEDTWait {
          playerFields(setup).head.text = "  "

          var closer: Timer = null
          closer = new Timer(
            25,
            _ =>
              Window.getWindows
                .collectFirst {
                  case dialog: JDialog
                      if dialog.isShowing && dialog.getTitle == "Invalid player setup" =>
                    dialog
                }
                .foreach: dialog =>
                  dialog.dispose()
                  closer.stop()
          )
          closer.start()
          setup.startButton.peer.doClick()
          closer.stop()
        }
      finally setup.stop()

  private def playerFields(setup: GUISetup): Vector[TextField] =
    setup.playerNamePanel.component
      .asInstanceOf[BoxPanel]
      .contents
      .collect { case row: BoxPanel =>
        row.contents.collect { case field: TextField => field }
      }
      .flatten
      .toVector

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
