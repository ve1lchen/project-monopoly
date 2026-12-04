package controller.command

import controller.GameController

class BuyPropertyCommand(controller: GameController) extends GameCommand:

  private val (playerIndex, field) =
    val state = controller.getState
    (state.currentPlayerIndex, state.getCurrentField())

  override def execute(): Unit =
    controller.buyProperty(playerIndex, field)

  def undo(): Unit =
    controller.undoBuy(playerIndex, field)
