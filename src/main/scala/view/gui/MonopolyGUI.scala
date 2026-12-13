package view.gui

import controller.Controller
import view.*

import java.awt.Dimension
import scala.swing.*

final class MonopolyGUI private (
                                  controller: Controller,
                                  board: BoardPanel,
                                  side: PlayerPanel,
                                  frame: MainFrame
                                ) extends PresentedGameUI(
  new GamePresenter(
    controller,
    CompositeRenderer(Seq(board, side)),
    SwingScheduler
  )
):

  private val window = new SwingWindow(frame)

  override protected def initialize(): Unit =
    window.start()

  override protected def shutdown(): Unit =
    window.stop()


object MonopolyGUI:

  def apply(controller: Controller): MonopolyGUI =
    val commandHandler = CommandHandler(controller)

    val board = new BoardPanel
    val side = new PlayerPanel(commandHandler)

    val frame = new MainFrame:
      title = "Monopoly"
      preferredSize = new Dimension(1120, 760)
      minimumSize = new Dimension(900, 650)

      contents = new BorderPanel:
        layout(board) = BorderPanel.Position.Center
        layout(side) = BorderPanel.Position.East

    new MonopolyGUI(controller, board, side, frame)
