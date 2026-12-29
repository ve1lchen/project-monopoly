package view.application.impl

import controller.Controller
import controller.setup.SelectedPlayersHandle
import view.application.Application
import view.application.Application.{
  GameFactory,
  GameUIFactory,
  SelectionUIFactory
}

final private[application] class GameApplication(
    selectionUIFactories: SelectionUIFactory,
    gameUIs: GameUIFactory
)(using gameFactory: GameFactory)
    extends Application:
  private val launcher = new GameLauncher

  private val selectionSession =
    new PlayerSelectionSession(startGame)

  private val selectionUIs =
    selectionUIFactories(selectionSession.submit, () => selectionSession.stop())

  override def start(): Unit =
    selectionUIs.foreach(selectionSession.attach)
    selectionSession.start()

  private def startGame(players: SelectedPlayersHandle): Unit =
    val session = launcher.launch(players)
    gameUIs(session.controller).foreach(session.attach)
    session.start()
