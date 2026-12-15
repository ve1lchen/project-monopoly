package model.events

import model.{ChanceField, Field, State}

class ChanceHandler extends EventHandler:
  override def handle(
      event: Field,
      state: State
  ): Option[State] =

    event match
      case ChanceField => Some(state)
      case _           => None
