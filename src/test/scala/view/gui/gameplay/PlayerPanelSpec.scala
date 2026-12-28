package view.gui.gameplay

import configuration.DefaultConfiguration.given
import view.gui.gameplay.impl.*

import controller.Controller
import model.data.Player
import model.dice.Dice
import model.events.EventHandler
import model.state.State
import model.undo.UndoHistory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.gui.theme.GUITheme

import java.awt.Component
import java.awt.Container
import java.awt.Font
import javax.swing.JLabel

class PlayerPanelSpec extends AnyWordSpec with Matchers:

  private def labels(panel: PlayerPanel): Vector[JLabel] =
    allLabels(panel).filter(_.getText != "Players")

  private def allLabels(panel: PlayerPanel): Vector[JLabel] =
    descendants(panel.peer).collect { case label: JLabel =>
      label
    }

  private def descendants(component: Component): Vector[Component] =
    component +: (component match
      case container: Container =>
        container.getComponents.toVector.flatMap(descendants)
      case _ => Vector.empty)

  private def render(panel: PlayerPanel, state: State): Unit =
    panel.render(
      Controller(state, Dice(), UndoHistory(), EventHandler()).getViewState
    )

  "PlayerPanel" should:
    "show each player in order with the current player highlighted without a turn glyph" in:
      val panel = new PlayerPanel
      val state = State(
        players = Vector(
          Player("Alice", money = 1200, position = 4, id = 0),
          Player("Renee", money = 900, position = 1, id = 1)
        ),
        currentPlayerIndex = 1
      )

      render(panel, state)

      val displayed = labels(panel)
      val heading   = allLabels(panel).find(_.getText == "Players").get
      heading.getFont.getSize shouldBe 20
      heading.getFont.getStyle shouldBe Font.BOLD
      heading.getForeground shouldBe GUITheme.standard.accent
      displayed.map(_.getText) shouldBe Vector(
        "Alice — 1200 — Space 5",
        "Renee — 900 — Space 2"
      )
      displayed(0).getForeground shouldBe GUITheme.standard.ink
      displayed(0).getBackground shouldBe GUITheme.standard.surface
      displayed(0).isOpaque shouldBe true
      displayed(0).getFont.isBold shouldBe false
      displayed(0).getFont.getSize shouldBe GUITheme.standard.bodyFont.getSize
      displayed(1).getForeground shouldBe GUITheme.standard.ink
      displayed(1).getBackground shouldBe GUITheme.standard.accent
      displayed(1).getFont.isBold shouldBe true
      displayed(1).getFont.getSize shouldBe GUITheme.standard.buttonFont.getSize

    "show player rows without a scrollbar" in:
      val panel = new PlayerPanel
      render(
        panel,
        State(
          Vector.tabulate(4)(index =>
            Player(s"Player ${index + 1}", id = index)
          )
        )
      )

      descendants(panel.peer).exists(
        _.isInstanceOf[javax.swing.JScrollPane]
      ) shouldBe false

    "size the player list for its rows, gaps, and border" in:
      val panel = new PlayerPanel
      render(
        panel,
        State(
          Vector(Player("Alice", id = 0), Player("Renee", id = 1)),
          currentPlayerIndex = 1
        )
      )

      val rowHeight      = labels(panel).map(_.getPreferredSize.height).max
      val playerCount    = 2
      val insets         = panel.playerList.peer.getInsets
      val expectedHeight = playerCount * rowHeight +
        (playerCount - 1) * GUITheme.standard.rowGap + insets.top + insets.bottom

      panel.setPlayerCount(playerCount) shouldBe expectedHeight
      panel.playerList.peer.getPreferredSize.height shouldBe expectedHeight

    "reject a non-positive player count when sizing the list" in:
      val panel = new PlayerPanel

      val error = intercept[IllegalArgumentException]:
        panel.setPlayerCount(0)

      error.getMessage should include("Player count must be positive")

    "replace old player rows when rendering an updated state" in:
      val panel = new PlayerPanel
      render(
        panel,
        State(Vector(Player("Alice", id = 0), Player("Renee", id = 1)))
      )
      render(panel, State(Vector(Player("Charlie", position = 8, id = 2))))

      labels(panel).map(_.getText) shouldBe Vector("Charlie — 1500 — Space 9")
