package view.gui.gameplay.impl

import controller.viewstate.{ViewField, ViewFieldKind, ViewGameState, ViewState}
import view.StateRenderer
import view.gui.theme.GUITheme

import java.awt.{Color, Dimension, Font}
import scala.swing.*

final private[gameplay] class BoardPanel(using
    private val theme: GUITheme
) extends BorderPanel
    with StateRenderer:

  private case class TilePresentation(text: String, background: Color)

  private val tileSize = new Dimension(68, 58)

  background = theme.background
  border = Swing.EmptyBorder(
    theme.panelPadding,
    theme.panelPadding,
    theme.panelPadding,
    theme.panelPadding
  )

  private var tileButtons: Vector[Button] = Vector.empty

  private val initialGrid = new GridPanel(1, 1)
  initialGrid.background = theme.background
  initialGrid.peer.add(createEmptyCell().peer)
  private val boardScrollPane = new ScrollPane(initialGrid):
    background = theme.background
  theme.styleScrollBar(boardScrollPane.peer.getVerticalScrollBar)
  theme.styleScrollBar(boardScrollPane.peer.getHorizontalScrollBar)
  boardScrollPane.verticalScrollBarPolicy = ScrollPane.BarPolicy.AsNeeded
  boardScrollPane.horizontalScrollBarPolicy = ScrollPane.BarPolicy.AsNeeded
  boardScrollPane.peer.getViewport.setBackground(theme.background)
  layout(boardScrollPane) = BorderPanel.Position.Center

  override def render(viewState: ViewState): Unit =
    render(viewState.gameState)

  private def render(state: ViewGameState): Unit =
    val fields = state.board.fields
    if tileButtons.size != fields.size then rebuildGrid(fields.size)

    fields.zipWithIndex.foreach { case (space, i) =>
      val button       = tileButtons(i)
      val presentation = tilePresentation(space, i, state)
      button.text = presentation.text
      button.background = presentation.background
    }

  private def tilePresentation(
      field: ViewField,
      index: Int,
      state: ViewGameState
  ): TilePresentation =
    val playerMarkers =
      state.players
        .filter(_.position == index)
        .map(_.name.take(1).toUpperCase)
        .mkString(" ")

    val price =
      if field.kind == ViewFieldKind.Property && !state.propertyMap.contains(
          index
        )
      then s"$$${field.price.getOrElse(0)}"
      else ""

    val background = field.kind match
      case ViewFieldKind.Property => theme.tileProperty
      case ViewFieldKind.Chance   => theme.tileChance
      case ViewFieldKind.Tax      => theme.tileTax
      case ViewFieldKind.Other    => theme.tileNeutral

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
    grid.background = theme.background
    cells.foreach(cell => grid.peer.add(cell.peer))
    boardScrollPane.contents = grid
    boardScrollPane.peer.getViewport.setBackground(theme.background)
    boardScrollPane.revalidate()
    revalidate()
    repaint()

  private def gridSideLength(fieldCount: Int): Int =
    (fieldCount + 3) / 4 + 1

  private def createTileButton(): Button =
    val button = new Button("")
    button.font = theme.tileFont
    button.preferredSize = tileSize
    button.background = theme.tileNeutral
    button.foreground = theme.ink
    button.opaque = true
    button.peer.setContentAreaFilled(true)
    button.peer.setFocusPainted(false)
    button.border = Swing.LineBorder(theme.ink, 1)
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
      background = theme.tileEmpty
      foreground = theme.ink
      border = Swing.EmptyBorder(0, 0, 0, 0)
      font = new Font("SansSerif", Font.PLAIN, 10)
      preferredSize = tileSize
