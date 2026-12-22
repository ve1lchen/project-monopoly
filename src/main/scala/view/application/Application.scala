package view.application

import scala.annotation.targetName
import controller.Controller
import model.board.Board
import model.data.Player
import model.dice.Dice
import model.events.EventHandler
import model.state.State
import model.undo.UndoHistory
import view.{GameUI, PlayerSelection}
import view.application.impl.GameApplication

trait Application:

  def start(): Unit

object Application:
  type Factory            = () => Application
  type SelectionUIFactory = (Vector[Player] => Unit, () => Unit) => Vector[
    PlayerSelection
  ]
  type GameUIFactory = Controller => Vector[GameUI]

  @targetName("applyConfigured")
  def apply()(using
      selectionUIFactories: SelectionUIFactory,
      gameUIs: GameUIFactory,
      diceFactory: Dice.Factory,
      undoHistoryFactory: UndoHistory.Factory,
      eventHandlerFactory: EventHandler.Factory,
      boardLayout: Board.Layout,
      boardFactory: Board.Factory,
      stateFactory: State.Factory,
      controllerFactory: Controller.Factory
  ): Application =
    apply(selectionUIFactories, gameUIs)

  def apply(
      selectionUIFactories: SelectionUIFactory,
      gameUIs: GameUIFactory
  )(using
      diceFactory: Dice.Factory,
      undoHistoryFactory: UndoHistory.Factory,
      eventHandlerFactory: EventHandler.Factory,
      boardLayout: Board.Layout,
      boardFactory: Board.Factory,
      stateFactory: State.Factory,
      controllerFactory: Controller.Factory
  ): Application =
    GameApplication(selectionUIFactories, gameUIs)(using
      diceFactory,
      undoHistoryFactory,
      eventHandlerFactory,
      boardLayout,
      boardFactory,
      stateFactory,
      controllerFactory
    )
