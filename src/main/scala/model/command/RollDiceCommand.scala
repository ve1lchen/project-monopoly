package model.command

import controller.Controller
import model.{Dice, GameState}

class RollDiceCommand(dice: Dice) extends SnapshotCommand:

  lazy val diceRoll: (Int, Int) = dice.roll

  override protected def perform(
                                  state: GameState
                                ): Option[GameState] =
    state.turnState.roll(state, diceRoll)

  /** Prevents undoing random dice outcomes. */
  override def isUndoable: Boolean = false
