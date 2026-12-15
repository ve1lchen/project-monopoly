package model.command

import controller.Controller
import model.{Dice, State}

class RollDiceCommand(dice: Dice) extends SnapshotCommand:

  lazy val diceRoll: (Int, Int) = dice.roll

  override protected def perform(
      state: State
  ): Option[State] =
    state.turnState.roll(state, diceRoll)

  /** Prevents undoing random dice outcomes. */
  override def isUndoable: Boolean = false
