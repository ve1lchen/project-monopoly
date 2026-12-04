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


  rollButton.reactions += { case ButtonClicked(_) =>
    controller.undoManager.doStep(RollDiceCommand(controller)) }

  buyButton.reactions += { case ButtonClicked(_) =>
    controller.undoManager.doStep(BuyPropertyCommand(controller))}

  endButton.reactions += { case ButtonClicked(_) =>
    controller.undoManager.doStep(EndTurnCommand(controller)) }

  private val actions = new GridPanel(3, 1):
    contents ++= Seq(rollButton, buyButton, endButton)

  layout(heading) = BorderPanel.Position.North
  layout(new ScrollPane(playerList) { preferredSize = new Dimension(220, 230) }) =
    BorderPanel.Position.Center
  layout(new BorderPanel {
    layout(new Label("Game log")) = BorderPanel.Position.North
    layout(new ScrollPane(status)) = BorderPanel.Position.Center
  }) = BorderPanel.Position.South
  layout(actions) = BorderPanel.Position.East

  def render(state: GameState): Unit =
    playerList.contents.clear()
    state.players.zipWithIndex.foreach { case (p, i) =>
      val marker = if (i == state.currentPlayerIndex) "▶ " else "  "
      playerList.contents += new Label(s"$marker${p.name} — ${p.money} — space ${p.position + 1}"):
        foreground = Color.BLACK
    }
    playerList.revalidate()
    buyButton.enabled = state.getCurrentField().isInstanceOf[PropertyField]
