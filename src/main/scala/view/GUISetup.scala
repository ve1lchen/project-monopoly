package view

import model.GameSetup

import java.awt.{Color, Dimension, Font}
import scala.swing.*
import scala.swing.event.{ButtonClicked, SelectionChanged}

object GUISetup:

  private val frame: MainFrame = new MainFrame:
    title = "Monopoly - Player Setup"
    preferredSize = new Dimension(500, 450)
    resizable = false

  def show(): Unit =

    val titleLabel: Label = new Label("PLAYER SETUP"):
      font = new Font("Arial", Font.BOLD, 30)
      foreground = Color.WHITE

    val playerCountLabel: Label = new Label("Number of players:"):
      foreground = Color.WHITE

    val playerCount = new ComboBox(Seq(2, 3, 4))
    playerCount.selection.item = 2

    val nameFields: BoxPanel = new BoxPanel(Orientation.Vertical):
      background = new Color(30, 100, 70)

    var fields: Vector[TextField] = Vector.empty

    def updateNameFields(): Unit =
      nameFields.contents.clear()

      fields = Vector.tabulate(playerCount.selection.item) { i =>
        val nameLabel = new Label(s"Player ${i + 1} name:"):
          foreground = Color.WHITE

        val nameField = new TextField(s"Player ${i + 1}", 15)

        nameFields.contents += nameLabel
        nameFields.contents += nameField
        nameFields.contents += Swing.VStrut(10)

        nameField
      }

      nameFields.revalidate()
      nameFields.repaint()

    val startButton = new Button("Start Game")
    val backButton = new Button("Back")

    val mainPanel: BoxPanel = new BoxPanel(Orientation.Vertical):
      background = new Color(30, 100, 70)
      border = Swing.EmptyBorder(20, 40, 20, 40)

      contents += titleLabel
      contents += Swing.VStrut(25)
      contents += playerCountLabel
      contents += playerCount
      contents += Swing.VStrut(20)
      contents += nameFields
      contents += Swing.VStrut(20)
      contents += startButton
      contents += Swing.VStrut(10)
      contents += backButton

    updateNameFields()

    frame.contents = mainPanel

    frame.pack()
    frame.centerOnScreen()
    frame.visible = true

    frame.listenTo(playerCount.selection)
    frame.listenTo(startButton, backButton)

    frame.reactions += {
      case SelectionChanged(`playerCount`) =>
        updateNameFields()

      case ButtonClicked(`startButton`) =>
        val names = fields.map(_.text.trim)

        GameSetup.createPlayers(names) match
          case Right(players) =>
            if PlayerSelection.submit(players) then
              close()
            else
              Dialog.showMessage(
                frame,
                "The game has already been initialized.",
                "Game initialized",
                Dialog.Message.Warning
              )

          case Left(error) =>
            Dialog.showMessage(
              frame,
              error,
              "Invalid player setup",
              Dialog.Message.Error
            )

      case ButtonClicked(`backButton`) =>
        close()
        MainMenu.show()
    }

  def close(): Unit =
    Swing.onEDT {
      frame.dispose()
    }
