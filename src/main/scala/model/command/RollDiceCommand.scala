package model.command

import model.dice.Dice
import model.events.EventHandler
import model.state.State

class RollDiceCommand(
    dice: Dice,
    eventHandler: EventHandler
) extends SnapshotCommand:

  lazy val diceRoll: (Int, Int) = dice.roll

  override protected def perform(
      state: State
  ): Option[State] =
    state.turnState.roll(state, diceRoll)(using eventHandler)

  /** Prevents undoing random dice outcomes. */
  override def isUndoable: Boolean = false
