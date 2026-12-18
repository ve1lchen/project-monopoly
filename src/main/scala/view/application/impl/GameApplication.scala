package view.application.impl

import controller.Controller
import model.dice.Dice
import model.data.Player
import view.application.Application
import view.{GameUI, PlayerSelection}

final private[application] class GameApplication(
    selectionUIFactories: (Vector[Player] => Unit, () => Unit) => Vector[
      PlayerSelection
    ],
    gameUIs: Controller => Vector[GameUI]
)(using
    dice: Dice
) extends Application:
  private val launcher = new GameLauncher(using dice)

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
