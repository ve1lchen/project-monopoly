package controller.command

import controller.GameController

class BuyPropertyCommand(controller: GameController)
    extends SnapshotCommand(controller):

  override protected def perform(): Unit =
    val state = controller.getState
    controller.buyProperty(
      state.currentPlayerIndex,
      state.getCurrentField()
    )
