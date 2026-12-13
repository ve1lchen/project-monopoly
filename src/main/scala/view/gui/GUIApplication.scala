package view.gui

import model.Player
import view.PlayerSelection

final class GUIApplication(
                            onPlayersSelected: Vector[Player] => Unit
                          ) extends PlayerSelection:

  private lazy val mainMenu =
    new MainMenu(
      onNewGame = () => showPlayerSetup()
    )

  private lazy val setup: GUISetup =
    new GUISetup(
      onPlayersSelected = onPlayersSelected,
      onBack = () =>
        setup.hide()
        mainMenu.show()
    )

  override def start(): Unit =
    mainMenu.show()

  override def stop(): Unit =
    mainMenu.hide()
    setup.hide()

  private def showPlayerSetup(): Unit =
    mainMenu.hide()
    setup.show()
