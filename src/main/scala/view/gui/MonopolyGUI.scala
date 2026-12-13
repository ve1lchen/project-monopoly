package view.gui

import controller.{Controller, Observer}
import model.GameState

import java.awt.Dimension
import scala.swing.*

trait GameStateRenderer:
  def render(state: GameState): Unit


final class GamePresenter(
                           controller: Controller,
                           renderers: Seq[GameStateRenderer]
                         ) extends Observer:

  @volatile
  private var disposed = false

  controller.addObserver(this)

  Swing.onEDT {
    refresh()
  }

  private def refresh(): Unit =
    if !disposed then
      val state = controller.getState
      renderers.foreach(_.render(state))

  override def update(): Unit =
    Swing.onEDT {
      refresh()
    }

  def dispose(): Unit =
    disposed = true
    controller.removeObserver(this)


final class MonopolyGUI(controller: Controller) extends GUIGameUI:

  private val board = new BoardPanel
  private val side  = new PlayerPanel(controller)

  private val presenter = GamePresenter(controller, Seq(board, side))

  override protected val frame: MainFrame = new MainFrame:
    title = "Monopoly"
    preferredSize = new Dimension(1120, 760)
    minimumSize = new Dimension(900, 650)

    contents = new BorderPanel:
      layout(board) = BorderPanel.Position.Center
      layout(side) = BorderPanel.Position.East

  override def stop(): Unit =
    presenter.dispose()
    super.stop()
