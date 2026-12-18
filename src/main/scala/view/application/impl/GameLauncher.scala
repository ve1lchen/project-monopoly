package view.application.impl

import controller.Controller
import model.data.Player
import model.dice.Dice
import model.state.impl.GameState
import model.undo.UndoHistory

final private[application] class GameLauncher(using
    dice: Dice,
    undoHistoryFactory: () => UndoHistory
):

  def launch(players: Vector[Player]): GameSession =
    new GameSession(
      Controller(GameState(players = players))(using
        dice,
        undoHistoryFactory
      )
    )
