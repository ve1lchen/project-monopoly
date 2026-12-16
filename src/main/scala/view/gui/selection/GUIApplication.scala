package view.gui.selection

import model.data.Player
import model.setup.GameSetup
import view.{ManagedLifecycle, PlayerSelection}

final class GUIApplication(
    onPlayersSelected: Vector[Player] => Unit,
    gameSetup: GameSetup,
    onExit: () => Unit = () => ()
) extends ManagedLifecycle,
      PlayerSelection:

  private[selection] lazy val mainMenu: MainMenu =
    new MainMenu(
      onNewGame = () => screenHost.showSetup(),
      onExit = () => onExit()
    )

  private[selection] lazy val setup: GUISetup =
    new GUISetup(
      onPlayersSelected = onPlayersSelected,
      onBack = () => screenHost.showMainMenu(),
      gameSetup = gameSetup
    )

  private lazy val screenHost = new ExclusiveScreenHost(
    () => mainMenu,
    () => setup
  )

  override protected def doStart(): Unit =
    screenHost.start()

  override protected def doStop(): Unit =
    screenHost.stop()
