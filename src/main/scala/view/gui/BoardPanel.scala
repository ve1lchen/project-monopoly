package view.gui

import controller.ViewState
import model.{ChanceField, GameState, PropertyField, TaxField}
import view.StateRenderer

import java.awt.{Color, Dimension, Font}
import scala.swing.*

private[gui] final class BoardPanel extends GridPanel(11, 11) with StateRenderer:

  private val cells: Array[Component] =
    Array.fill[Component](121) {
      new Label(""):
        horizontalAlignment = Alignment.Center
        verticalAlignment = Alignment.Center
        opaque = true
        background = new Color(232, 232, 222)
        border = Swing.LineBorder(Color.DARK_GRAY, 1)
        font = new Font("SansSerif", Font.PLAIN, 10)
        preferredSize = new Dimension(68, 58)
    }

  private val spaceCoords: Vector[(Int, Int)] =
    Vector((10, 10)) ++
      (9 to 1 by -1).map(c => (10, c)) ++
      Vector((10, 0)) ++
      (9 to 1 by -1).map(r => (r, 0)) ++
      Vector((0, 0)) ++
      (1 to 9).map(c => (0, c)) ++
      Vector((0, 10)) ++
      (1 to 9).map(r => (r, 10))

  private val tileButtons: Vector[Button] =
    Vector.tabulate(40) { i =>
      val button = new Button("")
      button.font = new Font("SansSerif", Font.BOLD, 9)
      button.preferredSize = new Dimension(68, 58)
      button.background = new Color(250, 250, 240)
      button.border = Swing.LineBorder(Color.DARK_GRAY, 1)

      val (r, c) = spaceCoords(i)
      cells(r * 11 + c) = button

      button
    }

  contents ++= cells

  override def render(viewState: ViewState): Unit =
    render(viewState.gameState)

  private def render(state: GameState): Unit =
    state.board.fields.zipWithIndex.foreach { case (space, i) =>

      if i < tileButtons.size then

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
          s"<html><center>${space.name}<br>" +
            s"<small>$price</small><br>" +
            s"<b>$playerMarkers</b></center></html>"

        button.background = space match
          case _: PropertyField => new Color(245, 240, 220)
          case ChanceField      => new Color(255, 190, 90)
          case _: TaxField      => new Color(245, 210, 210)
          case _                => new Color(250, 250, 240)
    }
