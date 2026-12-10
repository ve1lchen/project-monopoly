package view

import controller.{GameController, Observer}
import model.GameState

import java.awt.Dimension
import scala.swing.*

final class MonopolyGUI(controller: GameController)
  extends SimpleSwingApplication
    with Observer:

  private val board = new BoardPanel(controller)
  private val side = new PlayerPanel(controller)

  controller.addObserver(this)

  override def top: Frame =
    new MainFrame:
      title = "Monopoly"
      preferredSize = new Dimension(1120, 760)
      minimumSize = new Dimension(900, 650)

      contents = new BorderPanel:
        layout(board) = BorderPanel.Position.Center
        layout(side) = BorderPanel.Position.East

      refresh(controller.getState)

  private def refresh(state: GameState): Unit =
    board.render(state)
    side.render(state)

  override def update(): Unit =
    Swing.onEDT {
      refresh(controller.getState)
    }
