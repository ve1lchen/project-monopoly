package model.events

import model.board.Field
import model.state.State

private[model] class EventHandlerChain(
    handlers: List[EventHandler]
):

  def handle(
      event: Field,
      state: State
  ): Option[State] =
    handlers.view
      .flatMap(_.handle(event, state))
      .headOption

private[model] object EventHandlerChain:

  private val chain = EventHandlerChain(
    List(
      MoneyHandler(),
      ChestHandler(),
      ChanceHandler(),
      GoToJailHandler()
    )
  )

  def handle(
      event: Field,
      state: State
  ): Option[State] =
    chain.handle(event, state)
