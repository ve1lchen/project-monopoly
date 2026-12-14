package view.application

import controller.Controller
import model.Player
import view.{GameUI, PlayerSelection}

final class GameApplication(
                             selectionUIFactories: (Vector[Player] => Unit,
                               () => Unit) => Vector[PlayerSelection],
                             gameUIs: Controller => Vector[GameUI]
                           ):
  private val launcher = new GameLauncher

  private val selectionSession =
    new PlayerSelectionSession(startGame)

  private val selectionUIs =
    selectionUIFactories(selectionSession.submit,
      () => selectionSession.stop())

  def start(): Unit =
    selectionUIs.foreach(selectionSession.attach)
    selectionSession.start()

  private def startGame(players: Vector[Player]): Unit =
    val session = launcher.launch(players)
    gameUIs(session.controller).foreach(session.attach)
    session.start()
    