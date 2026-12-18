package view.gui.selection.impl

import view.ManagedLifecycle
import view.gui.impl.SwingWindow
import view.gui.selection.impl.GUISetup
import view.gui.theme.GUITheme

import java.awt.Dimension
import scala.swing.*
import scala.swing.event.ButtonClicked

final private[selection] class MainMenu(
    onNewGame: () => Unit,
    onExit: () => Unit = () => (),
    private val theme: GUITheme = GUITheme.standard
) extends ManagedLifecycle:

  private[selection] val newGameButton: Button = new Button("New Game")
  private[selection] val exitButton: Button    = new Button("Exit")
  theme.styleButton(newGameButton, theme.accent)
  theme.styleButton(exitButton, theme.secondary)

  private val titleLabel = new Label("MONOPOLY"):
    theme.styleHeading(this, 40)

  private[selection] val menuPanel = new BoxPanel(Orientation.Vertical):
    background = theme.background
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
