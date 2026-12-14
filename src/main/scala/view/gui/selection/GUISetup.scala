package view.gui.selection

import model.{GameSetup, Player}
import view.ManagedLifecycle
import view.gui.SwingWindow

import java.awt.{Color, Dimension, Font}
import scala.swing.*
import scala.swing.event.{ButtonClicked, SelectionChanged}

private[selection] final class GUISetup(
                      onPlayersSelected: Vector[Player] => Unit,
                      onBack: () => Unit
                    ) extends ManagedLifecycle:

  private[selection] val playerNamePanel = new PlayerNamePanel

  private[selection] val playerCount = new ComboBox(Seq(2, 3, 4))
  private[selection] val startButton = new Button("Start Game")
  private[selection] val backButton = new Button("Back")

  private val titleLabel = new Label("PLAYER SETUP"):
    font = new Font("Arial", Font.BOLD, 30)
    foreground = Color.WHITE

  private val playerCountLabel =
    new Label("Number of players:"):
      foreground = Color.WHITE

  private val mainPanel = new BoxPanel(Orientation.Vertical):
    background = new Color(30, 100, 70)
    border = Swing.EmptyBorder(20, 40, 20, 40)

    Seq(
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
    ).foreach(component => peer.add(component.peer))

  private[selection] val frame: MainFrame =
    new MainFrame:
      title = "Monopoly - Player Setup"
      preferredSize = new Dimension(500, 450)
      resizable = false
      contents = mainPanel

  private val window = new SwingWindow(frame)
  
  initialize()

  private def initialize(): Unit =
    playerCount.selection.item = 2
    playerNamePanel.setPlayerCount(2)

    frame.listenTo(playerCount.selection)
    frame.listenTo(startButton, backButton)

    frame.reactions += {

      case SelectionChanged(`playerCount`) =>
        playerNamePanel.setPlayerCount(
          playerCount.selection.item
        )

      case ButtonClicked(`startButton`) =>
        val names = playerNamePanel.playerNames

        GameSetup.createPlayers(names) match
          case Right(players) =>
            onPlayersSelected(players)

          case Left(error) =>
            Dialog.showMessage(
              frame,
              error,
              "Invalid player setup",
              Dialog.Message.Error
            )

      case ButtonClicked(`backButton`) =>
        onBack()
    }

  override protected def doStart(): Unit =
    window.start()

  override protected def doStop(): Unit =
    window.stop()
