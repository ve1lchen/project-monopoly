package view.gui.selection

import view.ManagedLifecycle
import view.gui.SwingWindow

import java.awt.{Color, Dimension, Font}
import scala.swing.*
import scala.swing.event.ButtonClicked

private[selection] final class MainMenu(
                      onNewGame: () => Unit,
                      onExit: () => Unit = () => ()
                    ) extends ManagedLifecycle:

  private[selection] val newGameButton: Button = new Button("New Game")
  private[selection] val exitButton: Button    = new Button("Exit")

  private val titleLabel = new Label("MONOPOLY"):
    font = new Font("Arial", Font.BOLD, 40)
    foreground = Color.WHITE

  private val menuPanel = new BoxPanel(Orientation.Vertical):
    background = new Color(30, 100, 70)

    Seq(
      Swing.VStrut(50),
      titleLabel,
      Swing.VStrut(40),
      newGameButton,
      Swing.VStrut(15),
      exitButton
    ).foreach(component => peer.add(component.peer))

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
