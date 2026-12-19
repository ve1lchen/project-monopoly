package model.events

import model.board.Field
import model.state.State

trait EventHandler:
  def handle(
      event: Field,
      state: State
  ): Option[State]

object EventHandler:
  type Factory = () => EventHandler

  def apply(): EventHandler = impl.EventHandlerChain
