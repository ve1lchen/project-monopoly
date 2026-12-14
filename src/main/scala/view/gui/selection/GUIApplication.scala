package view.gui.selection

import model.Player
import view.{ManagedLifecycle, PlayerSelection}

final class GUIApplication(
                            onPlayersSelected: Vector[Player] => Unit,
                            onExit: () => Unit = () => ()
                          ) extends ManagedLifecycle, PlayerSelection:

  private[selection] lazy val mainMenu: MainMenu =
    new MainMenu(
      onNewGame = () => screenHost.showSetup(),
      onExit = () => onExit()
    )

  private[selection] lazy val setup: GUISetup =
    new GUISetup(
      onPlayersSelected = onPlayersSelected,
      onBack = () => screenHost.showMainMenu()
    )

  private lazy val screenHost = new ExclusiveScreenHost(
    () => mainMenu,
    () => setup
  )

  override protected def doStart(): Unit =
    screenHost.start()

  override protected def doStop(): Unit =
    screenHost.stop()
