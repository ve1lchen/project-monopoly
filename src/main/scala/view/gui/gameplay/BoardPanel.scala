package view.gui.gameplay

import controller.ViewState
import model.{ChanceField, GameState, PropertyField, TaxField}
import view.StateRenderer
import view.gui.GUITheme

import java.awt.{Dimension, Font}
import scala.swing.*

private[gameplay] final class BoardPanel extends BorderPanel with StateRenderer:

  background = GUITheme.background
  border = Swing.EmptyBorder(GUITheme.panelPadding, GUITheme.panelPadding, GUITheme.panelPadding, GUITheme.panelPadding)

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
        case _: PropertyField => GUITheme.tileProperty
        case ChanceField      => GUITheme.tileChance
        case _: TaxField      => GUITheme.tileTax
        case _                => GUITheme.tileNeutral
    }

  private def rebuildGrid(fieldCount: Int): Unit =
    val side = (fieldCount + 3) / 4 + 1
    val cells = Array.fill[Component](side * side)(createEmptyCell())
    val positions = perimeterPositions(side)

    tileButtons = Vector.tabulate(fieldCount) { _ =>
      val button = new Button("")
      button.font = GUITheme.tileFont
      button.preferredSize = new Dimension(68, 58)
      button.background = GUITheme.tileNeutral
      button.foreground = GUITheme.ink
      button.opaque = true
      button.peer.setContentAreaFilled(true)
      button.peer.setFocusPainted(false)
      button.border = Swing.LineBorder(GUITheme.ink, 1)
      button
    }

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
      preferredSize = new Dimension(68, 58)
