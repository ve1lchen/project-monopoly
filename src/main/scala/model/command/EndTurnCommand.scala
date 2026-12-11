package model.command

import model.GameState

class EndTurnCommand extends SnapshotCommand:

  override protected def perform(
                                  state: GameState
                                ): Option[GameState] =
    state.turnState.endTurn(state)
