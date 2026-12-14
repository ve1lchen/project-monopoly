package view.gui.gameplay

import controller.ViewState
import model.{ChanceField, GameState, PropertyField, TaxField}
import view.StateRenderer

import java.awt.{Color, Dimension, Font}
import scala.swing.*

private[gameplay] final class BoardPanel extends BorderPanel with StateRenderer:

  private var tileButtons: Vector[Button] = Vector.empty

  private val initialGrid = new GridPanel(1, 1)
  initialGrid.peer.add(createEmptyCell().peer)
  private val boardScrollPane = new ScrollPane(initialGrid)
  boardScrollPane.verticalScrollBarPolicy = ScrollPane.BarPolicy.AsNeeded
  boardScrollPane.horizontalScrollBarPolicy = ScrollPane.BarPolicy.AsNeeded
  layout(boardScrollPane) = BorderPanel.Position.Center

  override def render(viewState: ViewState): Unit =
    render(viewState.gameState)

  private def render(state: GameState): Unit =
    val fields = state.board.fields
    if tileButtons.size != fields.size then rebuildGrid(fields.size)

    fields.zipWithIndex.foreach { case (space, i) =>

      val playerMarkers =
        state.players
          .filter(_.position == i)
          .map(_.name.take(1).toUpperCase)
          .mkString(" ")

      val price = space match
        case p: PropertyField if !state.propertyMap.contains(i) =>
          s"$$${p.price}"
        case _ => ""

      val button = tileButtons(i)

      button.text =
        s"<html><center>${space.name}<br><small>$price</small><br><b>$playerMarkers</b></center></html>"

      button.background = space match
        case _: PropertyField => new Color(245, 240, 220)
        case ChanceField      => new Color(255, 190, 90)
        case _: TaxField      => new Color(245, 210, 210)
        case _                => new Color(250, 250, 240)
    }

  private def rebuildGrid(fieldCount: Int): Unit =
    val side = (fieldCount + 3) / 4 + 1
    val cells = Array.fill[Component](side * side)(createEmptyCell())
    val positions = perimeterPositions(side)

    tileButtons = Vector.tabulate(fieldCount) { _ =>
      val button = new Button("")
      button.font = new Font("SansSerif", Font.BOLD, 9)
      button.preferredSize = new Dimension(68, 58)
      button.background = new Color(250, 250, 240)
      button.border = Swing.LineBorder(Color.DARK_GRAY, 1)
      button
    }

    positions.zip(tileButtons).foreach { case ((row, column), button) =>
      cells(row * side + column) = button
    }

    val grid = new GridPanel(side, side)
    cells.foreach(cell => grid.peer.add(cell.peer))
    boardScrollPane.contents = grid
    boardScrollPane.revalidate()
    revalidate()
    repaint()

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

  private def createEmptyCell(): Label =
    new Label(""):
      horizontalAlignment = Alignment.Center
      verticalAlignment = Alignment.Center
      opaque = true
      background = new Color(232, 232, 222)
      border = Swing.EmptyBorder(0, 0, 0, 0)
      font = new Font("SansSerif", Font.PLAIN, 10)
      preferredSize = new Dimension(68, 58)
