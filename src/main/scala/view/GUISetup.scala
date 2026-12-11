package view

import model.GameSetup

import java.awt.{Color, Dimension, Font}
import scala.swing._
import scala.swing.event.{ButtonClicked, SelectionChanged}

object GUISetup:

  private val playerNamePanel = new PlayerNamePanel

  private val playerCount = new ComboBox(Seq(2, 3, 4))
  playerCount.selection.item = 2

  private val startButton = new Button("Start Game")
  private val backButton = new Button("Back")

  private val titleLabel = new Label("PLAYER SETUP"):
    font = new Font("Arial", Font.BOLD, 30)
    foreground = Color.WHITE

  private val playerCountLabel = new Label("Number of players:"):
    foreground = Color.WHITE

  private val mainPanel = new BoxPanel(Orientation.Vertical):
    background = new Color(30, 100, 70)
    border = Swing.EmptyBorder(20, 40, 20, 40)

    contents ++= Seq(
      titleLabel,
      Swing.VStrut(25),
      playerCountLabel,
      playerCount,
      Swing.VStrut(20),
      playerNamePanel.component,
      Swing.VStrut(20),
      startButton,
      Swing.VStrut(10),
      backButton
    )

  private val frame = new MainFrame:
    title = "Monopoly - Player Setup"
    preferredSize = new Dimension(500, 450)
    resizable = false
    contents = mainPanel

  playerNamePanel.updatePlayerCount(2)

  frame.listenTo(playerCount.selection)
  frame.listenTo(startButton, backButton)

  frame.reactions += {
    case SelectionChanged(`playerCount`) =>
      playerNamePanel.updatePlayerCount(
        playerCount.selection.item
      )
      frame.pack()
      frame.centerOnScreen()

    case ButtonClicked(`startButton`) =>
      val names = playerNamePanel.getNames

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

  def show(): Unit =
    Swing.onEDT {
      frame.pack()
      frame.centerOnScreen()
      frame.visible = true
    }

  def close(): Unit =
    Swing.onEDT {
      frame.visible = false
    }
