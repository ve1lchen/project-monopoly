package view.gui.selection

import view.ManagedLifecycle
import view.gui.{GUITheme, SwingWindow}

import java.awt.Dimension
import scala.swing.*
import scala.swing.event.ButtonClicked

private[selection] final class MainMenu(
                      onNewGame: () => Unit,
                      onExit: () => Unit = () => ()
                    ) extends ManagedLifecycle:

  private[selection] val newGameButton: Button = new Button("New Game")
  private[selection] val exitButton: Button    = new Button("Exit")
  GUITheme.styleButton(newGameButton, GUITheme.accent)
  GUITheme.styleButton(exitButton, GUITheme.secondary)

  private val titleLabel = new Label("MONOPOLY"):
    GUITheme.styleHeading(this, 40)

  private[selection] val menuPanel = new BoxPanel(Orientation.Vertical):
    background = GUITheme.background
    border = Swing.EmptyBorder(24, 32, 24, 32)

    Seq(
      Swing.VGlue,
      titleLabel,
      Swing.VStrut(40),
      newGameButton,
      Swing.VStrut(15),
      exitButton,
      Swing.VGlue
    ).foreach { component =>
      component.peer.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT)
      peer.add(component.peer)
    }

  private[selection] val frame: MainFrame = new MainFrame:
    title = "Monopoly"
    preferredSize = new Dimension(500, 400)
    resizable = false

    contents = menuPanel

  private val window = new SwingWindow(frame)

  initialize()

  private def initialize(): Unit =
    frame.listenTo(newGameButton, exitButton)

    frame.reactions += {
      case ButtonClicked(`newGameButton`) =>
        onNewGame()

      case ButtonClicked(`exitButton`) =>
        onExit()
    }

  override protected def doStart(): Unit =
    window.start()

  override protected def doStop(): Unit =
    window.stop()
