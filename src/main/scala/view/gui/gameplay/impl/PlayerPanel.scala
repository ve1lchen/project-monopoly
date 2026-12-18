package view.gui.gameplay.impl

import controller.ViewState
import view.StateRenderer
import view.gui.theme.GUITheme

import java.awt.Dimension
import scala.swing.*

final private[gameplay] class PlayerPanel(
    private val theme: GUITheme = GUITheme.standard
) extends BorderPanel
    with StateRenderer:

  background = theme.background
  border = Swing.EmptyBorder(
    theme.panelPadding,
    theme.panelPadding,
    theme.panelPadding,
    theme.panelPadding
  )

  private val heading = new Label("Players"):
    font = theme.sectionHeadingFont
    foreground = theme.accent
    border = Swing.EmptyBorder(0, 0, 10, 0)

  private[gameplay] val playerList = new BoxPanel(Orientation.Vertical):
    background = theme.surface

  playerList.border = Swing.LineBorder(theme.ink, 1)

  private def playerLabel(text: String, isCurrentPlayer: Boolean): Label =
    new Label(text):
      foreground = theme.ink
      background = if isCurrentPlayer then theme.accent else theme.surface
      opaque = true
      border = Swing.EmptyBorder(8, 10, 8, 10)
      font = if isCurrentPlayer then theme.buttonFont else theme.bodyFont

  private val playerRowHeight = Vector(false, true)
    .map(isCurrent =>
      playerLabel(
        "Player — 1500 — Space 1",
        isCurrent
      ).peer.getPreferredSize.height
    )
    .max

  private def playerListHeight(playerCount: Int): Int =
    require(playerCount > 0, "Player count must be positive")
    playerCount * playerRowHeight + (playerCount - 1) * theme.rowGap + 2

  private[gameplay] def setPlayerCount(playerCount: Int): Int =
    val height = playerListHeight(playerCount)
    val size   = new Dimension(270, height)
    playerList.preferredSize = size
    playerList.minimumSize = size
    playerList.revalidate()
    height

  layout(heading) = BorderPanel.Position.North
  layout(playerList) = BorderPanel.Position.Center

  override def render(viewState: ViewState): Unit =
    playerList.peer.removeAll()

    val state = viewState.gameState

    state.players.zipWithIndex.foreach { case (player, index) =>

      val isCurrentPlayer = index == state.currentPlayerIndex
      val label           = playerLabel(
        s"${player.name} — ${player.money} — Space ${player.position + 1}",
        isCurrentPlayer
      )

      label.peer.setMaximumSize(
        new Dimension(Int.MaxValue, label.peer.getPreferredSize.height)
      )

      if index > 0 then playerList.peer.add(Swing.VStrut(theme.rowGap).peer)
      playerList.peer.add(label.peer)
    }

    playerList.revalidate()
    playerList.repaint()
