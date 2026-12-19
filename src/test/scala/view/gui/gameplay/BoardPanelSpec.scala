package view.gui.gameplay

import configuration.DefaultConfiguration.given
import view.gui.gameplay.impl.*

import controller.ViewState
import model.board.*
import model.command.*
import model.data.*
import model.dice.*
import model.economy.*
import model.events.*
import model.setup.*
import model.state.*
import model.state.impl.GameState
import model.turn.*
import model.undo.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.gui.theme.GUITheme

import java.awt.{Dimension, Font}
import javax.swing.border.LineBorder
import scala.swing.{Button, GridPanel, Label, ScrollPane}

class BoardPanelSpec extends AnyWordSpec with Matchers:

  private def grid(panel: BoardPanel): GridPanel =
    scrollPane(panel).contents.head.asInstanceOf[GridPanel]

  private def scrollPane(panel: BoardPanel): ScrollPane =
    panel.contents.head.asInstanceOf[ScrollPane]

  private def buttonAt(
      panel: BoardPanel,
      side: Int,
      row: Int,
      column: Int
  ): Button =
    grid(panel).contents(row * side + column).asInstanceOf[Button]

  private def perimeterPositions(side: Int): Vector[(Int, Int)] =
    val last = side - 1

    Vector((last, last)) ++
      (last - 1 to 1 by -1).map(column => (last, column)) ++
      Vector((last, 0)) ++
      (last - 1 to 1 by -1).map(row => (row, 0)) ++
      Vector((0, 0)) ++
      (1 until last).map(column => (0, column)) ++
      Vector((0, last)) ++
      (1 until last).map(row => (row, last))

  private def viewState(state: State): ViewState =
    new ViewState:
      override def gameState: State = state
      override def canUndo          = false
      override def canRedo          = false

  "BoardPanel" should:
    "place all 40 board tiles at the correct corners and edges" in:
      val panel = new BoardPanel
      panel.render(viewState(State(Vector(Player("Alice", id = 0)))))

      grid(panel).contents should have size 121
      buttonAt(panel, 11, 10, 10).text should include(StandardBoard.get(0).name)
      buttonAt(panel, 11, 10, 0).text should include(StandardBoard.get(10).name)
      buttonAt(panel, 11, 0, 0).text should include(StandardBoard.get(20).name)
      buttonAt(panel, 11, 0, 10).text should include(StandardBoard.get(30).name)
      buttonAt(panel, 11, 9, 10).text should include(StandardBoard.get(39).name)

    "place every field of a smaller board in board order" in:
      val panel = new BoardPanel
      val board = Board(StandardBoard.fields.take(6))
      val state = GameState(Vector(Player("Alice", id = 0))).copy(board = board)

      panel.render(viewState(state))

      grid(panel).contents should have size 9
      grid(panel).contents.collect { case button: Button =>
        button
      } should have size 6
      board.fields.indices.foreach { i =>
        val (row, column) = perimeterPositions(3)(i)
        buttonAt(panel, 3, row, column).text should include(
          board.fields(i).name
        )
      }

    "place every field of a larger board exactly once" in:
      val panel            = new BoardPanel
      val additionalFields =
        Vector[Field](
          ChestField,
          FreeParkingField,
          StartField(200),
          ChanceField,
          TaxField(25)
        )
      val board = Board(StandardBoard.fields ++ additionalFields)
      val state = GameState(Vector(Player("Alice", id = 0))).copy(board = board)

      panel.render(viewState(state))

      grid(panel).contents should have size 169
      val buttons = grid(panel).contents.collect { case button: Button =>
        button
      }
      buttons should have size board.size
      board.fields.indices.foreach { i =>
        val (row, column) = perimeterPositions(13)(i)
        buttonAt(panel, 13, row, column).text should include(
          board.fields(i).name
        )
      }

    "keep a larger board reachable through a scrollable viewport" in:
      val panel = new BoardPanel
      val board = Board(
        StandardBoard.fields ++ Vector.fill[Field](5)(StandardBoard.fields(1))
      )
      val state = GameState(Vector(Player("Alice", id = 0))).copy(board = board)

      panel.render(viewState(state))

      val boardScrollPane = scrollPane(panel)
      boardScrollPane.verticalScrollBarPolicy shouldBe ScrollPane.BarPolicy.AsNeeded
      boardScrollPane.horizontalScrollBarPolicy shouldBe ScrollPane.BarPolicy.AsNeeded
      panel.peer.setSize(400, 300)
      panel.peer.doLayout()
      boardScrollPane.peer.getSize shouldBe new Dimension(
        400 - 2 * GUITheme.standard.panelPadding,
        300 - 2 * GUITheme.standard.panelPadding
      )
      grid(panel).contents.collect { case button: Button =>
        button
      } should have size board.size

    "render prices, ownership, field colors, and every marker on a tile" in:
      val panel = new BoardPanel
      val state = GameState(
        Vector(
          Player("alice", position = 1, id = 0),
          Player("Bob", position = 1, id = 1)
        )
      )

      panel.render(viewState(state))

      val property = buttonAt(panel, 11, 10, 9)
      property.text shouldBe
        "<html><center>Mediterranean Avenue<br><small>$60</small><br><b>A B</b></center></html>"
      property.background shouldBe GUITheme.standard.tileProperty
      buttonAt(panel, 11, 10, 10).text should not include "$"
      buttonAt(panel, 11, 10, 6).background shouldBe GUITheme.standard.tileTax
      buttonAt(
        panel,
        11,
        10,
        3
      ).background shouldBe GUITheme.standard.tileChance
      buttonAt(
        panel,
        11,
        10,
        10
      ).background shouldBe GUITheme.standard.tileNeutral

      property.font.getStyle shouldBe Font.BOLD
      property.font shouldBe GUITheme.standard.tileFont
      property.foreground shouldBe GUITheme.standard.ink
      property.preferredSize shouldBe new Dimension(68, 58)
      property.peer.getBorder shouldBe a[LineBorder]

      val emptyCell = grid(panel).contents.collectFirst { case label: Label =>
        label
      }.get
      emptyCell.opaque shouldBe true
      emptyCell.background shouldBe GUITheme.standard.tileEmpty
      emptyCell.font.getStyle shouldBe Font.PLAIN
      emptyCell.font.getSize shouldBe 10
      emptyCell.preferredSize shouldBe new Dimension(68, 58)

      val ownedState = state.copy(propertyMap = Map(1 -> 0))
      panel.render(viewState(ownedState))
      buttonAt(panel, 11, 10, 9).text should not include "$60"
      buttonAt(panel, 11, 10, 9).text should include("<b>A B</b>")

      val movedState = ownedState.copy(
        players = state.players.map: player =>
          Player(
            name = player.name,
            money = player.money,
            position = 0,
            inJail = player.inJail,
            onVacation = player.onVacation,
            isBankrupt = player.isBankrupt,
            id = player.id
          )
      )
      panel.render(viewState(movedState))
      buttonAt(panel, 11, 10, 9).text should include("<b></b>")
      buttonAt(panel, 11, 10, 10).text should include("<b>A B</b>")

    "update variable-board details across state and board-size changes" in:
      val panel        = new BoardPanel
      val smallBoard   = Board(StandardBoard.fields.take(6))
      val initialState = GameState(
        Vector(Player("Alice", position = 1, id = 0))
      ).copy(board = smallBoard)

      panel.render(viewState(initialState))

      val smallGrid     = grid(panel)
      val smallProperty = buttonAt(panel, 3, 2, 1)
      smallProperty.text should include("$60")
      smallProperty.text should include("<b>A</b>")

      val updatedState = initialState.copy(
        players = Vector(Player("Alice", position = 5, id = 0)),
        propertyMap = Map(1 -> 0)
      )
      panel.render(viewState(updatedState))

      grid(panel) shouldBe smallGrid
      buttonAt(panel, 3, 2, 1) shouldBe smallProperty
      smallProperty.text should not include "$60"
      buttonAt(panel, 3, 0, 1).text should include("<b>A</b>")

      val largerBoard = Board(
        StandardBoard.fields ++ Vector.fill[Field](5)(StandardBoard.fields(1))
      )
      val largerState = updatedState.copy(
        board = largerBoard,
        players = Vector(Player("Bob", position = 40, id = 0)),
        propertyMap = Map.empty
      )
      panel.render(viewState(largerState))

      grid(panel) should not be smallGrid
      grid(panel).contents should have size 169
      val (row, column)  = perimeterPositions(13)(40)
      val largerProperty = buttonAt(panel, 13, row, column)
      largerProperty.text should include("$60")
      largerProperty.text should include("<b>B</b>")
