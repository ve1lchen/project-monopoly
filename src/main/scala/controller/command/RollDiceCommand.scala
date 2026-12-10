package controller.command

import controller.GameController

class RollDiceCommand(controller: GameController)
    extends SnapshotCommand(controller):

  lazy val diceRoll: (Int, Int) = controller.dice.roll

  override protected def perform(): Unit =
    controller.rollDice(diceRoll)

  /** Prevents players from undoing random dice outcomes to gain an unfair
    * advantage.
    */
  override def isUndoable: Boolean = false
