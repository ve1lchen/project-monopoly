package view.gui.gameplay

import controller.ViewState
import view.StateRenderer

import java.awt.{Color, Dimension, Font}
import scala.swing.*

private[gameplay] final class PlayerPanel
  extends BorderPanel with StateRenderer:

  private val heading = new Label("Players"):
    font = new Font("SansSerif", Font.BOLD, 18)

  private val playerList = new BoxPanel(Orientation.Vertical)

  private val playerScrollPane = new ScrollPane(playerList):
    preferredSize = new Dimension(220, 230)

  layout(heading) = BorderPanel.Position.North
  layout(playerScrollPane) = BorderPanel.Position.Center

  override def render(viewState: ViewState): Unit =
    playerList.peer.removeAll()

    val state = viewState.gameState

    state.players.zipWithIndex.foreach { case (player, index) =>

      val isCurrentPlayer = index == state.currentPlayerIndex
      val marker          = if isCurrentPlayer then "▶ " else "  "

      val playerLabel = new Label(
        s"$marker${player.name} — ${player.money} — Space ${player.position + 1}"
      ):
        foreground =
          if isCurrentPlayer then new Color(30, 120, 60)
          else Color.BLACK

        font =
          if isCurrentPlayer then new Font("SansSerif", Font.BOLD, 13)
          else new Font("SansSerif", Font.PLAIN, 13)

      playerList.peer.add(playerLabel.peer)
    }

    playerList.revalidate()
    playerList.repaint()
