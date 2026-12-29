package view.gui

import scala.swing.MainFrame

import view.Lifecycle

private[gui] object SwingWindow:
  def apply(frame: MainFrame): Lifecycle =
    new impl.SwingWindow(frame)
