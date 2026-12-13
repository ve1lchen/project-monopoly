package view.gui

import controller.Controller
import model.GameState
import view.gui.GameStateRenderer

import java.awt.{Color, Dimension, Font}
import scala.swing.*
import scala.swing.event.ButtonClicked

final class PlayerPanel(controller: Controller)
  extends BorderPanel with GameStateRenderer:

  private val heading = new Label("Players"):
    font = new Font("SansSerif", Font.BOLD, 18)

  private val playerList = new BoxPanel(Orientation.Vertical)

  private val rollButton = new Button("Roll dice")
  private val buyButton  = new Button("Buy property")
  private val endButton  = new Button("End turn")
  private val undoButton = new Button("Undo")
  private val redoButton = new Button("Redo")

  rollButton.reactions += { case ButtonClicked(_) =>
    controller.rollDice()
  }

  buyButton.reactions += { case ButtonClicked(_) =>
    controller.buyProperty()
  }

  endButton.reactions += { case ButtonClicked(_) =>
    controller.endTurn()
  }

  undoButton.reactions += { case ButtonClicked(_) =>
    controller.undo()
  }

  redoButton.reactions += { case ButtonClicked(_) =>
    controller.redo()
  }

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

  override def render(state: GameState): Unit =
    playerList.contents.clear()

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
    undoButton.enabled = controller.canUndo
    redoButton.enabled = controller.canRedo
