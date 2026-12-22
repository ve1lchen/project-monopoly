package view.application.impl

import controller.Controller
import model.board.Board
import model.data.Player
import model.dice.Dice
import model.events.EventHandler
import model.state.State
import model.undo.UndoHistory

final private[application] class GameLauncher(using
    boardLayout: Board.Layout,
    boardFactory: Board.Factory,
    stateFactory: State.Factory,
    controllerFactory: Controller.Factory,
    diceFactory: Dice.Factory,
    undoHistoryFactory: UndoHistory.Factory,
    eventHandlerFactory: EventHandler.Factory
):

  def launch(players: Vector[Player]): GameSession =
    val dice  = diceFactory()
    val state = stateFactory(
      players,
      0,
      false,
      Map.empty,
      Map.empty,
      boardFactory(boardLayout),
      None,
      State.defaultTurnState
    )

    new GameSession(
      controllerFactory(
        state,
        dice,
        undoHistoryFactory(),
        eventHandlerFactory()
      )
    )
