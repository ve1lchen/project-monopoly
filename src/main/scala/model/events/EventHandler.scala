package model.events

import model.board.Field
import model.state.State

private[model] trait EventHandler:
  def handle(
      event: Field,
      state: State
  ): Option[State]

private[model] object EventHandler:
  def apply(): EventHandler =
    impl.EventHandlerChain
