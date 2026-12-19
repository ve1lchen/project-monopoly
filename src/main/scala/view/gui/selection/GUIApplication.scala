package view.gui.selection

import model.data.Player
import model.setup.GameSetup
import view.gui.theme.GUITheme
import view.{ManagedLifecycle, PlayerSelection}
import view.gui.selection.impl.{ExclusiveScreenHost, GUISetup, MainMenu}

final class GUIApplication(
    onPlayersSelected: Vector[Player] => Unit,
    onExit: () => Unit = () => ()
)(using
    gameSetup: GameSetup,
    theme: GUITheme
) extends ManagedLifecycle,
      PlayerSelection:

  private[selection] lazy val mainMenu: MainMenu =
    new MainMenu(
      onNewGame = () => screenHost.showSetup(),
      onExit = () => onExit()
    )(using theme)

  private[selection] lazy val setup: GUISetup =
    new GUISetup(
      onPlayersSelected = onPlayersSelected,
      onBack = () => screenHost.showMainMenu()
    )(using gameSetup, theme)

  private lazy val screenHost = new ExclusiveScreenHost(
    () => mainMenu,
    () => setup
  )

  override protected def doStart(): Unit =
    screenHost.start()

  override protected def doStop(): Unit =
    screenHost.stop()
