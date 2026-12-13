package view.gui

import controller.Controller
import model.GameState
import view.Command.*
import view.{Command, CommandHandler, StateRenderer, ViewState}

import java.awt.{Color, Dimension, Font}
import scala.swing.*
import scala.swing.event.ButtonClicked

final class PlayerPanel(commandHandler: CommandHandler)
  extends BorderPanel with StateRenderer:

  private val heading = new Label("Players"):
    font = new Font("SansSerif", Font.BOLD, 18)

  private val playerList = new BoxPanel(Orientation.Vertical)

  private val rollButton = new Button("Roll dice")
  private val buyButton  = new Button("Buy property")
  private val endButton  = new Button("End turn")
  private val undoButton = new Button("Undo")
  private val redoButton = new Button("Redo")

  private def bind(
                    button: Button,
                    command: Command
                  ): Unit =
    button.reactions += {
      case ButtonClicked(_) =>
        commandHandler.execute(command)
    }

  bind(rollButton, Command.Roll)
  bind(buyButton, Command.Buy)
  bind(endButton, Command.EndTurn)
  bind(undoButton, Command.Undo)
  bind(redoButton, Command.Redo)

  private val actions = new FlowPanel(FlowPanel.Alignment.Left)(
    rollButton,
    buyButton,
    endButton,
    undoButton,
    redoButton
  )

  private val playerScrollPane = new ScrollPane(playerList):
    preferredSize = new Dimension(220, 230)

  layout(heading) = BorderPanel.Position.North
  layout(playerScrollPane) = BorderPanel.Position.Center
  layout(actions) = BorderPanel.Position.South

  override def render(viewState: ViewState): Unit =
    playerList.contents.clear()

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

      playerList.contents += playerLabel
    }

    playerList.revalidate()
    playerList.repaint()

    buyButton.enabled = state.canBuy

    rollButton.enabled = state.canRoll
    endButton.enabled = state.canEnd
    undoButton.enabled = viewState.canUndo
    redoButton.enabled = viewState.canRedo
