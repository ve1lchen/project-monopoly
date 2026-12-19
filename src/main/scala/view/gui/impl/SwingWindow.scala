package view.gui.impl

import scala.swing.*

import view.ManagedLifecycle

final private[gui] class SwingWindow(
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
