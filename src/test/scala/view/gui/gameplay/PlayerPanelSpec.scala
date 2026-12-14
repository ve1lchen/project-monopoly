package view.gui.gameplay

import controller.ViewState
import model.{GameState, Player}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import java.awt.{Color, Font}
import java.awt.Component
import java.awt.Container
import javax.swing.JLabel

class PlayerPanelSpec extends AnyWordSpec with Matchers:

  private def labels(panel: PlayerPanel): Vector[JLabel] =
    allLabels(panel).filter(_.getText != "Players")

  private def allLabels(panel: PlayerPanel): Vector[JLabel] =
    descendants(panel.peer).collect {
      case label: JLabel => label
    }

  private def descendants(component: Component): Vector[Component] =
    component +: (component match
      case container: Container => container.getComponents.toVector.flatMap(descendants)
      case _ => Vector.empty
    )

  private def render(panel: PlayerPanel, state: GameState): Unit =
    panel.render(ViewState(state, canUndo = false, canRedo = false))

  "PlayerPanel" should:
    "show each player in order with the current player's marker and styling" in:
      val panel = new PlayerPanel
      val state = GameState(
        players = Vector(
          Player("Alice", money = 1200, position = 4, id = 0),
          Player("Renee", money = 900, position = 1, id = 1)
        ),
        currentPlayerIndex = 1
      )

      render(panel, state)

      val displayed = labels(panel)
      val heading = allLabels(panel).find(_.getText == "Players").get
      heading.getFont.getSize shouldBe 18
      heading.getFont.getStyle shouldBe Font.BOLD
      displayed.map(_.getText) shouldBe Vector(
        "  Alice — 1200 — Space 5",
        "▶ Renee — 900 — Space 2"
      )
      displayed(0).getForeground shouldBe Color.BLACK
      displayed(0).getFont.isBold shouldBe false
      displayed(0).getFont.getSize shouldBe 13
      displayed(1).getForeground shouldBe new Color(30, 120, 60)
      displayed(1).getFont.isBold shouldBe true
      displayed(1).getFont.getSize shouldBe 13

    "replace old player rows when rendering an updated state" in:
      val panel = new PlayerPanel
      render(
        panel,
        GameState(Vector(Player("Alice", id = 0), Player("Renee", id = 1)))
      )
      render(panel, GameState(Vector(Player("Charlie", position = 8, id = 2))))

      labels(panel).map(_.getText) shouldBe Vector("▶ Charlie — 1500 — Space 9")