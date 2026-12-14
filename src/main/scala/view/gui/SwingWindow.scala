package view.gui

import scala.swing.*

import view.ManagedLifecycle

private[gui] final class SwingWindow(
                         frame: MainFrame
                       ) extends ManagedLifecycle:

  override protected def doStart(): Unit =
    Swing.onEDT:
      frame.pack()
      frame.centerOnScreen()
      frame.visible = true

  override protected def doStop(): Unit =
    Swing.onEDT:
      frame.visible = false
