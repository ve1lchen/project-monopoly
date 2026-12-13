package view.gui

import controller.Controller
import view.{CommandHandler, GamePresenter}

import java.awt.Dimension
import scala.swing.*

final class MonopolyGUI(controller: Controller) extends GUIGameUI:

  private val commandHandler = CommandHandler(controller)

  private val board = new BoardPanel
  private val side  = new PlayerPanel(commandHandler)

  private val presenter = GamePresenter(
    controller, Seq(board, side), task => Swing.onEDT(task()))

  override protected val frame: MainFrame = new MainFrame:
    title = "Monopoly"
    preferredSize = new Dimension(1120, 760)
    minimumSize = new Dimension(900, 650)

    contents = new BorderPanel:
      layout(board) = BorderPanel.Position.Center
      layout(side) = BorderPanel.Position.East

  override def start(): Unit =
    presenter.start()
    super.start()

  override def stop(): Unit =
    presenter.stop()
    super.stop()
