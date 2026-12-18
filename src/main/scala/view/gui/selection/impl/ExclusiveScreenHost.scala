package view.gui.selection.impl

import view.{Lifecycle, ManagedLifecycle}
import view.gui.selection.impl.GUISetup
import view.gui.selection.impl.MainMenu

final private[selection] class ExclusiveScreenHost(
    mainMenu: () => Lifecycle,
    setup: () => Lifecycle
) extends ManagedLifecycle:

  private var activeScreen: Option[Lifecycle] = None

  def showMainMenu(): Unit =
    switchTo(mainMenu())

  def showSetup(): Unit =
    switchTo(setup())

  override protected def doStart(): Unit =
    showMainMenu()

  override protected def doStop(): Unit =
    stopActiveScreen()

  private def switchTo(next: Lifecycle): Unit =
    if !activeScreen.contains(next) then
      stopActiveScreen()
      next.start()
      activeScreen = Some(next)

  private def stopActiveScreen(): Unit =
    val previousScreen = activeScreen
    activeScreen = None
    previousScreen.foreach(_.stop())
