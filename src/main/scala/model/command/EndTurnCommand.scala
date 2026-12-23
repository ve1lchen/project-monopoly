package model.command

import model.state.State

/** Attempts to end the current turn.
  *
  * Delegates transition validation to the current turn state. Successful
  * transitions can be undone and redone using stored snapshots.
  */
class EndTurnCommand extends SnapshotCommand:

  override protected def perform(
      state: State
  ): Option[State] =
    state.turnState.endTurn(state)
