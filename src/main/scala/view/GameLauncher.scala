package view

import model.{GameState, Player}

final class GameLauncher:

  def launch(players: Vector[Player]): GameSession =
    new GameSession(
      GameState(players = players)
    )
