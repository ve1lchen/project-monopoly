package model.events

import model.{Field, GameState}

trait EventHandler:
  def handle(
              event: Field,
              gameState: GameState
            ): Option[GameState]
