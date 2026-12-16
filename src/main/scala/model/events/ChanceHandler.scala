package model.events

import model.board.{ChanceField, Field}
import model.state.State

private[events] class ChanceHandler extends EventHandler:
  override def handle(
      event: Field,
      state: State
  ): Option[State] =

    event match
      case ChanceField => Some(state)
      case _           => None
