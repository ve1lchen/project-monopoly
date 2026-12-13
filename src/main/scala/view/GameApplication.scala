package view

import model.Player

final class GameApplication(
                             selectionUIFactories: (Vector[Player] => Unit) => Vector[PlayerSelection],
                             gameUIs: GameSession => Vector[GameUI]
                           ):
  private val launcher = new GameLauncher

  private val selectionSession =
    new PlayerSelectionSession(startGame)

  private val selectionUIs =
    selectionUIFactories(selectionSession.submit)

  def start(): Unit =
    selectionUIs.foreach(selectionSession.attach)
    selectionSession.start()

  private def startGame(players: Vector[Player]): Unit =
    val session = launcher.launch(players)
    gameUIs(session).foreach(session.attach)
    session.start()
    