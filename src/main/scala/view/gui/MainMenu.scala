package view.gui

import java.awt.{Color, Dimension, Font}
import scala.swing.*
import scala.swing.event.ButtonClicked

final class MainMenu(
                      onNewGame: () => Unit
                    ) extends FrameView:

  private[view] val newGameButton: Button = new Button("New Game")
  private[view] val exitButton: Button    = new Button("Exit")

  private val titleLabel = new Label("MONOPOLY"):
    font = new Font("Arial", Font.BOLD, 40)
    foreground = Color.WHITE

  private val menuPanel = new BoxPanel(Orientation.Vertical):
    background = new Color(30, 100, 70)

    contents ++= Seq(
      Swing.VStrut(50),
      titleLabel,
      Swing.VStrut(40),
      newGameButton,
      Swing.VStrut(15),
      exitButton
    )

  override protected val frame: MainFrame = new MainFrame:
    title = "Monopoly"
    preferredSize = new Dimension(500, 400)
    resizable = false

    contents = menuPanel

  initialize()

  private def initialize() =
    frame.listenTo(newGameButton, exitButton)

    frame.reactions += {
      case ButtonClicked(`newGameButton`) =>
        onNewGame()

      case ButtonClicked(`exitButton`) =>
        sys.exit(0)
    }
