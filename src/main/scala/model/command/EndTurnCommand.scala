package model.command

import model.state.State

class EndTurnCommand extends SnapshotCommand:

  override protected def perform(
      state: State
  ): Option[State] =
    state.turnState.endTurn(state)
