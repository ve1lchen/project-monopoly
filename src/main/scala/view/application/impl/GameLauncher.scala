package view.application.impl

import controller.Controller
import model.data.Player
import model.dice.Dice
import model.state.impl.GameState

final private[application] class GameLauncher(using dice: Dice):

  def launch(players: Vector[Player]): GameSession =
    new GameSession(
      Controller(GameState(players = players))(using
        dice
      )
    )
