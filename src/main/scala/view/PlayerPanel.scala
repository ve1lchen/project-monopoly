package view

import controller.GameController
import controller.command.{BuyPropertyCommand, EndTurnCommand, RollDiceCommand}
import model.{GameState, PropertyField}

import java.awt.{Color, Dimension, Font}
import scala.swing.*
import scala.swing.event.ButtonClicked

final class PlayerPanel(controller: GameController) extends BorderPanel:
  private val heading = new Label("Players"):
    font = new Font("SansSerif", Font.BOLD, 18)

  private val playerList = new BoxPanel(Orientation.Vertical)

  private val status = new TextArea:
    rows = 5
    lineWrap = true
    wordWrap = true
    editable = false
    background = new Color(245, 245, 245)

  private val rollButton = new Button("Roll dice")
  private val buyButton = new Button("Buy property")
  private val endButton = new Button("End turn")
  private val undoButton = new Button("Undo")
  private val redoButton = new Button("Redo")


  rollButton.reactions += {
    case ButtonClicked(_) =>
      controller.undoManager.doStep(RollDiceCommand(controller))
  }

  buyButton.reactions += {
    case ButtonClicked(_) =>
      controller.undoManager.doStep(BuyPropertyCommand(controller))
  }

  endButton.reactions += {
    case ButtonClicked(_) =>
      controller.undoManager.doStep(EndTurnCommand(controller))
  }

  undoButton.reactions += {
    case ButtonClicked(_) =>
      controller.undoManager.undoStep()
  }

  redoButton.reactions += {
    case ButtonClicked(_) =>
      controller.undoManager.redoStep()
  }


  private val actions = new GridPanel(3, 1):
    contents ++= Seq(
      rollButton,
      buyButton,
      endButton,
      undoButton,
      redoButton
    )

  private val playerScrollPane = new ScrollPane(playerList):
    preferredSize = new Dimension(220, 230)

  private val gameLog = new BorderPanel:
    layout(new Label("Game log")) = BorderPanel.Position.North
    layout(new ScrollPane(status)) = BorderPanel.Position.Center

  layout(heading) = BorderPanel.Position.North
  layout(playerScrollPane) = BorderPanel.Position.Center
  layout(gameLog) = BorderPanel.Position.South
  layout(actions) = BorderPanel.Position.East


  def render(state: GameState): Unit =
    playerList.contents.clear()

    state.players.zipWithIndex.foreach { case (player, index) =>

      val isCurrentPlayer = index == state.currentPlayerIndex
      val marker = if isCurrentPlayer then "▶ " else "  "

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

    buyButton.enabled =
      state.getCurrentField().isInstanceOf[PropertyField]
