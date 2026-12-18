package view.gui.gameplay

import controller.Controller
import view.*
import view.gui.gameplay.impl.{BoardPanel, GameActionPanel, PlayerPanel}
import view.gui.impl.SwingWindow
import view.gui.theme.GUITheme
import view.impl.{CompositeRenderer, GamePresenter, PresentedGameUI}

import java.awt.Dimension
import scala.swing.*

final class MonopolyGUI private (
    controller: Controller,
    board: BoardPanel,
    players: PlayerPanel,
    actions: GameActionPanel,
    presenter: GamePresenter,
    private[gameplay] val frame: MainFrame,
    window: SwingWindow
) extends PresentedGameUI(
      presenter
    ):

  override protected def frontendLifecycle: Lifecycle = window

object MonopolyGUI:

  def apply(controller: Controller)(using
      theme: GUITheme,
      scheduler: SwingPresenterScheduler
  ): MonopolyGUI =
    val commandHandler = CommandHandler(controller)

    val board            = new BoardPanel(using theme)
    val players          = new PlayerPanel(using theme)
    val actions          = new GameActionPanel(commandHandler)(using theme)
    val presenter        = new GamePresenter(
      controller,
      new CompositeRenderer(Seq(board, players, actions)),
      scheduler
    )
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

    val window = new SwingWindow(frame)

    new MonopolyGUI(
      controller,
      board,
      players,
      actions,
      presenter,
      frame,
      window
    )
