package view.application.impl

import controller.Controller
import model.data.Player
import model.state.impl.GameState

final private[application] class GameLauncher:

  def launch(players: Vector[Player]): GameSession =
    new GameSession(
      Controller(GameState(players = players))
    )
