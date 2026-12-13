package view.gui

import model.Player
import view.{ManagedLifecycle, PlayerSelection}

final class GUIApplication(
                            onPlayersSelected: Vector[Player] => Unit,
                            onExit: () => Unit = () => ()
                          ) extends ManagedLifecycle, PlayerSelection:

  private lazy val mainMenu =
    new MainMenu(
      onNewGame = () => showSetup(),
      onExit = () => onExit()
    )

  private lazy val setup: GUISetup =
    new GUISetup(
      onPlayersSelected = onPlayersSelected,
      onBack = () => showMainMenu()
    )

  private var activeScreen: Option[ManagedLifecycle] = None

  override protected def doStart(): Unit =
    showMainMenu()

  override protected def doStop(): Unit =
    activeScreen.foreach(_.stop())
    activeScreen = None

  private def switchTo(
                        next: ManagedLifecycle
                      ): Unit =
    if !activeScreen.contains(next) then
      activeScreen.foreach(_.stop())
      activeScreen = None

      next.start()
      activeScreen = Some(next)

  private def showMainMenu(): Unit =
    switchTo(mainMenu)

  private def showSetup(): Unit =
    switchTo(setup)
