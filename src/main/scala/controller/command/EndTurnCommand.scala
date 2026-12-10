package controller.command

import controller.GameController

class EndTurnCommand(controller: GameController)
    extends SnapshotCommand(controller):

  override protected def perform(): Unit =
    controller.endTurn()
