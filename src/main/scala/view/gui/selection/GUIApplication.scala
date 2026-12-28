package view.gui.selection

import controller.setup.{PlayerSetup, SelectedPlayersHandle}
import view.gui.theme.GUITheme
import view.{ManagedLifecycle, PlayerSelection}
import view.gui.selection.impl.{ExclusiveScreenHost, GUISetup, MainMenu}

final class GUIApplication(
    onPlayersSelected: SelectedPlayersHandle => Unit,
    onExit: () => Unit = () => ()
)(using
    playerSetup: PlayerSetup,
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
    )(using playerSetup, theme)

  private lazy val screenHost = new ExclusiveScreenHost(
    () => mainMenu,
    () => setup
  )

  override protected def doStart(): Unit =
    screenHost.start()

  override protected def doStop(): Unit =
    screenHost.stop()
