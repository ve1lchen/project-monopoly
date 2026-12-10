package view

import java.awt.{Color, Dimension, Font}
import scala.swing.*
import scala.swing.event.ButtonClicked

object MainMenu:

  private var menuFrame: Option[MainFrame] = None

  def show(): Unit =
    Swing.onEDT {
      if menuFrame.isEmpty then
        val frame: MainFrame = new MainFrame:
          title = "Monopoly"
          preferredSize = new Dimension(500, 400)
          resizable = false

          val titleLabel: Label = new Label("MONOPOLY"):
            font = new Font("Arial", Font.BOLD, 40)
            foreground = Color.WHITE

          val newGameButton = new Button("New Game")
          val exitButton    = new Button("Exit")

          val menuPanel: BoxPanel = new BoxPanel(Orientation.Vertical):
            background = new Color(30, 100, 70)

            contents ++= Seq(
              Swing.VStrut(50),
              titleLabel,
              Swing.VStrut(40),
              newGameButton,
              Swing.VStrut(15),
              exitButton
            )

          contents = menuPanel
          centerOnScreen()

          listenTo(newGameButton, exitButton)

          reactions += {
            case ButtonClicked(`newGameButton`) =>
              MainMenu.close()
              GUISetup.show()

            case ButtonClicked(`exitButton`) =>
              sys.exit(0)
          }

        menuFrame = Some(frame)

      menuFrame.foreach { frame =>
        frame.pack()
        frame.centerOnScreen()
        frame.visible = true
      }
    }

  def close(): Unit =
    Swing.onEDT {
      menuFrame.foreach(_.dispose())
      menuFrame = None
    }
