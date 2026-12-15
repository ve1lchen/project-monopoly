package model.events

import model.{Field, State}

class EventHandlerChain(
    handlers: List[EventHandler]
):

  def handle(
      event: Field,
      state: State
  ): Option[State] =
    handlers.view
      .flatMap(_.handle(event, state))
      .headOption

object EventHandlerChain:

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
