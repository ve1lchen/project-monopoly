package model.events

import model.{Field, State}

trait EventHandler:
  def handle(
      event: Field,
      state: State
  ): Option[State]
