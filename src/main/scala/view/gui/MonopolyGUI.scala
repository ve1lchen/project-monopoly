package view.gui

import controller.Controller
import view.*

import java.awt.Dimension
import scala.swing.*

final class MonopolyGUI private (
                                  controller: Controller,
                                  board: BoardPanel,
                                  players: PlayerPanel,
                                  actions: GameActionPanel,
                                  frame: MainFrame
                                ) extends PresentedGameUI(
  new GamePresenter(
    controller,
    CompositeRenderer(Seq(board, players, actions)),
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
    val players = new PlayerPanel
    val actions = new GameActionPanel(commandHandler)

    val side = new BorderPanel:
      layout(players) = BorderPanel.Position.Center
      layout(actions) = BorderPanel.Position.South

    val frame = new MainFrame:
      title = "Monopoly"
      preferredSize = new Dimension(1120, 760)
      minimumSize = new Dimension(900, 650)

      contents = new BorderPanel:
        layout(board) = BorderPanel.Position.Center
        layout(side) = BorderPanel.Position.East

    new MonopolyGUI(controller, board, players, actions, frame)
