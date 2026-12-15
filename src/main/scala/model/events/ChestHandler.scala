package model.events

import model.{ChestField, Field, State}

class ChestHandler extends EventHandler:
  override def handle(
      event: Field,
      state: State
  ): Option[State] =

    event match
      case ChestField => Some(state)
      case _          => None
