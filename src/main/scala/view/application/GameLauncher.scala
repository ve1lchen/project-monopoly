package view.application

import controller.Controller
import model.data.Player
import model.state.GameState

final private[view] class GameLauncher:

  def launch(players: Vector[Player]): GameSession =
    new GameSession(
      Controller(GameState(players = players))
    )
