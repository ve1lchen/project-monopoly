package view.application.impl

import controller.Controller
import model.board.Board
import model.data.Player
import model.dice.Dice
import model.events.EventHandler
import model.state.State
import model.undo.UndoHistory
import view.application.Application
import view.application.Application.{GameUIFactory, SelectionUIFactory}

final private[application] class GameApplication(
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
) extends Application:
  private val launcher = new GameLauncher(using
    boardLayout,
    boardFactory,
    stateFactory,
    controllerFactory,
    diceFactory,
    undoHistoryFactory,
    eventHandlerFactory
  )

  private val selectionSession =
    new PlayerSelectionSession(startGame)

  private val selectionUIs =
    selectionUIFactories(selectionSession.submit, () => selectionSession.stop())

  override def start(): Unit =
    selectionUIs.foreach(selectionSession.attach)
    selectionSession.start()

  private def startGame(players: Vector[Player]): Unit =
    val session = launcher.launch(players)
    gameUIs(session.controller).foreach(session.attach)
    session.start()
