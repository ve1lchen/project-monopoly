package model.events

import model.{ChestField, Field, GameState}

class ChestHandler extends EventHandler:
  override def handle(
      event: Field,
      gameState: GameState
  ): Option[GameState] =

    event match
      case ChestField => Some(gameState)
      case _          => None
