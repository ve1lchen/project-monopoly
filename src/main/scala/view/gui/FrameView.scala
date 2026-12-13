package view.gui

import view.{GameUI, PlayerSelection}

import scala.swing.*

trait FrameView:

  protected def frame: MainFrame

  def show(): Unit =
    Swing.onEDT:
      configureFrame()
      frame.visible = true

  def hide(): Unit =
    Swing.onEDT:
      frame.visible = false

  protected def configureFrame(): Unit =
    frame.pack()
    frame.centerOnScreen()

trait GUIGameUI extends GameUI with FrameView:
  override def start(): Unit = show()

  override def stop(): Unit = hide()
  
trait GUIPlayerSelection extends PlayerSelection with FrameView:
  override def start(): Unit = show()

  override def stop(): Unit = hide()
  