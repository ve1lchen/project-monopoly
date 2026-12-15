package view.application

import controller.GameController
import model.{GameState, Player}

final private[view] class GameLauncher:

  def launch(players: Vector[Player]): GameSession =
    new GameSession(
      GameController(GameState(players = players))
    )
