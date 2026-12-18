package view.gui.gameplay

import controller.Controller
import view.*
import view.gui.impl.SwingWindow
import view.gui.gameplay.impl.{BoardPanel, GameActionPanel, PlayerPanel}
import view.gui.theme.GUITheme
import view.impl.{
  CompositeRenderer,
  GamePresenter,
  PresentedGameUI,
  SwingScheduler
}

import java.awt.Dimension
import scala.swing.*

final class MonopolyGUI private (
    controller: Controller,
    board: BoardPanel,
    players: PlayerPanel,
    actions: GameActionPanel,
    private[gameplay] val frame: MainFrame
) extends PresentedGameUI(
      new GamePresenter(
        controller,
        CompositeRenderer(Seq(board, players, actions)),
        SwingScheduler
      )
    ):

  private val window = new SwingWindow(frame)

  override protected def frontendLifecycle: Lifecycle = window

object MonopolyGUI:

  def apply(
      controller: Controller,
      theme: GUITheme = GUITheme.standard
  ): MonopolyGUI =
    val commandHandler = CommandHandler(controller)

    val board            = new BoardPanel(theme)
    val players          = new PlayerPanel(theme)
    val actions          = new GameActionPanel(commandHandler, theme)
    val playerCount      = controller.getViewState.gameState.players.size
    val playerListHeight = players.setPlayerCount(playerCount)
    val minimumHeight    = 454 + theme.rowGap + playerListHeight

    val side = new BorderPanel:
      background = theme.background
      border = Swing.EmptyBorder(
        theme.panelPadding,
        theme.panelPadding,
        theme.panelPadding,
        theme.panelPadding
      )
      preferredSize = new Dimension(320, 700)
      layout(players) = BorderPanel.Position.Center
      layout(actions) = BorderPanel.Position.South

    val frame = new MainFrame:
      title = "Monopoly"
      preferredSize = new Dimension(1200, 800)
      minimumSize = new Dimension(900, minimumHeight)

      contents = new BorderPanel:
        background = theme.background
        border = Swing.EmptyBorder(8, 8, 8, 8)
        layout(board) = BorderPanel.Position.Center
        layout(side) = BorderPanel.Position.East

    new MonopolyGUI(controller, board, players, actions, frame)
