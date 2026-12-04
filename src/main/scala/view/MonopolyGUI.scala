package view

import controller.{GameController, Observer}
import model.GameState

import java.awt.Dimension
import scala.swing.*

final class MonopolyGUI(controller: GameController) extends MainFrame, Observer:

  controller.addObserver(this)

  title = "Monopoly"
  preferredSize = new Dimension(1120, 760)
  minimumSize = new Dimension(900, 650)

  private val board = new BoardPanel(controller)
  private val side = new PlayerPanel(controller)

  contents = new BorderPanel:
    layout(board) = BorderPanel.Position.Center
    layout(side) = BorderPanel.Position.East

  private def refresh(state: GameState): Unit =
    board.render(state)
    side.render(state)

  override def update(): Unit =
    refresh(controller.getState)
  
  refresh(controller.getState)