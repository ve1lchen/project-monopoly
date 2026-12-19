package model.events.impl

import model.board.Field
import model.events.EventHandler
import model.state.State

private[events] class EventHandlerChain(
    handlers: List[EventHandler]
) extends EventHandler:

  override def handle(
      event: Field,
      state: State
  ): Option[State] =
    handlers.view
      .flatMap(_.handle(event, state))
      .headOption

private[events] object EventHandlerChain
    extends EventHandlerChain(
      List(
        MoneyHandler(),
        ChestHandler(),
        ChanceHandler(),
        GoToJailHandler()
      )
    )
