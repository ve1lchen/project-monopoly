package model.events

import model.board.{ChestField, Field}
import model.state.State

private[model] class ChestHandler extends EventHandler:
  override def handle(
      event: Field,
      state: State
  ): Option[State] =

    event match
      case ChestField => Some(state)
      case _          => None
