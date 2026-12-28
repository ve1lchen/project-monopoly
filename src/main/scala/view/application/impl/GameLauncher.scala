package view.application.impl

import controller.setup.SelectedPlayersHandle
import view.application.Application.GameFactory

final private[application] class GameLauncher(using gameFactory: GameFactory):

  def launch(players: SelectedPlayersHandle): GameSession =
    new GameSession(gameFactory(players))
