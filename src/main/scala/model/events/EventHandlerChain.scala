package model.events

import model.{Field, GameState}

class EventHandlerChain(
                         handlers: List[EventHandler]
                       ):

  def handle(
              event: Field,
              gameState: GameState
            ): Option[GameState] =
    handlers.view
      .flatMap(_.handle(event, gameState))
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
              gameState: GameState
            ): Option[GameState] =
    chain.handle(event, gameState)
