package view.gui

import controller.ViewState
import model.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import java.awt.Color
import scala.swing.Button

class BoardPanelSpec extends AnyWordSpec with Matchers:

  private def buttonAt(panel: BoardPanel, row: Int, column: Int): Button =
    panel.contents(row * 11 + column).asInstanceOf[Button]

  private def viewState(state: GameState): ViewState =
    ViewState(state, canUndo = false, canRedo = false)

  "BoardPanel" should:
    "place all 40 board tiles at the correct corners and edges" in:
      val panel = new BoardPanel
      panel.render(viewState(GameState(Vector(Player("Alice", id = 0)))))

      panel.contents should have size 121
      buttonAt(panel, 10, 10).text should include(StandardBoard.get(0).name)
      buttonAt(panel, 10, 0).text should include(StandardBoard.get(10).name)
      buttonAt(panel, 0, 0).text should include(StandardBoard.get(20).name)
      buttonAt(panel, 0, 10).text should include(StandardBoard.get(30).name)
      buttonAt(panel, 9, 10).text should include(StandardBoard.get(39).name)

    "render prices, ownership, field colors, and every marker on a tile" in:
      val panel = new BoardPanel
      val state = GameState(
        Vector(
          Player("alice", position = 1, id = 0),
          Player("Bob", position = 1, id = 1)
        )
      )

      panel.render(viewState(state))

      val property = buttonAt(panel, 10, 9)
      property.text shouldBe
        "<html><center>Mediterranean Avenue<br><small>$60</small><br><b>A B</b></center></html>"
      property.background shouldBe new Color(245, 240, 220)
      buttonAt(panel, 10, 6).background shouldBe new Color(245, 210, 210)
      buttonAt(panel, 10, 3).background shouldBe new Color(255, 190, 90)
      buttonAt(panel, 10, 10).background shouldBe new Color(250, 250, 240)

      val ownedState = state.copy(propertyMap = Map(1 -> 0))
      panel.render(viewState(ownedState))
      buttonAt(panel, 10, 9).text should not include "$60"
      buttonAt(panel, 10, 9).text should include("<b>A B</b>")

      val movedState = ownedState.copy(
        players = state.players.map(_.copy(position = 0))
      )
      panel.render(viewState(movedState))
      buttonAt(panel, 10, 9).text should include("<b></b>")
      buttonAt(panel, 10, 10).text should include("<b>A B</b>")

    "ignore fields beyond the 40 displayed board tiles" in:
      val panel = new BoardPanel
      val state = GameState(Vector(Player("Alice", id = 0))).copy(
        board = MBoard(StandardBoard.fields :+ ChestField)
      )

      panel.render(viewState(state))

      panel.contents should have size 121
      buttonAt(panel, 9, 10).text should include(StandardBoard.get(39).name)