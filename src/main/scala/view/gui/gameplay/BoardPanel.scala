package view.gui.gameplay

import controller.ViewState
import model.board.{ChanceField, Field, PropertyField, TaxField}
import model.state.State
import view.StateRenderer
import view.gui.GUITheme

import java.awt.{Color, Dimension, Font}
import scala.swing.*

final private[gameplay] class BoardPanel extends BorderPanel with StateRenderer:

  private case class TilePresentation(text: String, background: Color)

  private val tileSize = new Dimension(68, 58)

  background = GUITheme.background
  border = Swing.EmptyBorder(
    GUITheme.panelPadding,
    GUITheme.panelPadding,
    GUITheme.panelPadding,
    GUITheme.panelPadding
  )

  private var tileButtons: Vector[Button] = Vector.empty

  private val initialGrid = new GridPanel(1, 1)
  initialGrid.background = GUITheme.background
  initialGrid.peer.add(createEmptyCell().peer)
  private val boardScrollPane = new ScrollPane(initialGrid):
    background = GUITheme.background
  GUITheme.styleScrollBar(boardScrollPane.peer.getVerticalScrollBar)
  GUITheme.styleScrollBar(boardScrollPane.peer.getHorizontalScrollBar)
  boardScrollPane.verticalScrollBarPolicy = ScrollPane.BarPolicy.AsNeeded
  boardScrollPane.horizontalScrollBarPolicy = ScrollPane.BarPolicy.AsNeeded
  boardScrollPane.peer.getViewport.setBackground(GUITheme.background)
  layout(boardScrollPane) = BorderPanel.Position.Center

  override def render(viewState: ViewState): Unit =
    render(viewState.gameState)

  private def render(state: State): Unit =
    val fields = state.board.fields
    if tileButtons.size != fields.size then rebuildGrid(fields.size)

    fields.zipWithIndex.foreach { case (space, i) =>
      val button       = tileButtons(i)
      val presentation = tilePresentation(space, i, state)
      button.text = presentation.text
      button.background = presentation.background
    }

  private def tilePresentation(
      field: Field,
      index: Int,
      state: State
  ): TilePresentation =
    val playerMarkers =
      state.players
        .filter(_.position == index)
        .map(_.name.take(1).toUpperCase)
        .mkString(" ")

    val price = field match
      case p: PropertyField if !state.propertyMap.contains(index) =>
        s"$$${p.price}"
      case _ => ""

    val background = field match
      case _: PropertyField => GUITheme.tileProperty
      case ChanceField      => GUITheme.tileChance
      case _: TaxField      => GUITheme.tileTax
      case _                => GUITheme.tileNeutral

    TilePresentation(
      s"<html><center>${field.name}<br><small>$price</small><br><b>$playerMarkers</b></center></html>",
      background
    )

  private def rebuildGrid(fieldCount: Int): Unit =
    val side      = gridSideLength(fieldCount)
    val cells     = Array.fill[Component](side * side)(createEmptyCell())
    val positions = perimeterPositions(side)

    tileButtons = Vector.fill(fieldCount)(createTileButton())

    positions.zip(tileButtons).foreach { case ((row, column), button) =>
      cells(row * side + column) = button
    }

    val grid = new GridPanel(side, side)
    grid.background = GUITheme.background
    cells.foreach(cell => grid.peer.add(cell.peer))
    boardScrollPane.contents = grid
    boardScrollPane.peer.getViewport.setBackground(GUITheme.background)
    boardScrollPane.revalidate()
    revalidate()
    repaint()

  private def gridSideLength(fieldCount: Int): Int =
    (fieldCount + 3) / 4 + 1

  private def createTileButton(): Button =
    val button = new Button("")
    button.font = GUITheme.tileFont
    button.preferredSize = tileSize
    button.background = GUITheme.tileNeutral
    button.foreground = GUITheme.ink
    button.opaque = true
    button.peer.setContentAreaFilled(true)
    button.peer.setFocusPainted(false)
    button.border = Swing.LineBorder(GUITheme.ink, 1)
    button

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
      background = GUITheme.tileEmpty
      foreground = GUITheme.ink
      border = Swing.EmptyBorder(0, 0, 0, 0)
      font = new Font("SansSerif", Font.PLAIN, 10)
      preferredSize = tileSize
