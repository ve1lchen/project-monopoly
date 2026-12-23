package model.command

import model.dice.Dice
import model.events.EventHandler
import model.state.State

/** Executes a dice roll using the supplied dependencies.
  *
  * Dice values are evaluated lazily and cached for the lifetime of the command
  * instance.
  *
  * A successful state-changing roll creates a story barrier to prevent
  * manipulation or random outcomes.
  *
  * @param dice
  *   the dice provider used for the roll
  * @param eventHandler
  *   the handler used to process movement events
  */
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
