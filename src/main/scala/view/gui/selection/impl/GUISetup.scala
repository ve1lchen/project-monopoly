package view.gui.selection.impl

import model.data.Player
import model.setup.GameSetup
import view.ManagedLifecycle
import view.gui.impl.SwingWindow
import view.gui.selection.impl.PlayerNamePanel
import view.gui.theme.GUITheme

import java.awt.Dimension
import scala.swing.*
import scala.swing.event.{ButtonClicked, SelectionChanged}

final private[selection] class GUISetup(
    onPlayersSelected: Vector[Player] => Unit,
    onBack: () => Unit,
    gameSetup: GameSetup,
    private val theme: GUITheme = GUITheme.standard
) extends ManagedLifecycle:

  private[selection] val playerNamePanel = new PlayerNamePanel(theme)

  private[selection] val playerCount = new ComboBox(Seq(2, 3, 4))
  private[selection] val startButton = new Button("Start Game")
  private[selection] val backButton  = new Button("Back")
  theme.styleButton(startButton, theme.accent)
  theme.styleButton(backButton, theme.secondary)

  private val titleLabel = new Label("PLAYER SETUP"):
    theme.styleHeading(this, 30)

  private[selection] val playerCountLabel =
    new Label("Number of players:"):
      foreground = theme.muted
      font = theme.bodyFont

  theme.styleComboBox(playerCount)
  private val playerCountSize = new Dimension(96, 34)
  playerCount.peer.setPreferredSize(playerCountSize)
  playerCount.peer.setMinimumSize(playerCountSize)
  playerCount.peer.setMaximumSize(playerCountSize)

  private[selection] val playerCountRow = new BoxPanel(Orientation.Horizontal):
    Seq(playerCountLabel, Swing.HStrut(10), playerCount).foreach(component =>
      peer.add(component.peer)
    )
  playerCountRow.peer.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT)
  playerCountRow.peer.setMaximumSize(playerCountRow.peer.getPreferredSize)

  Seq(startButton, backButton).foreach { button =>
    button.peer.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT)
    button.peer.setMaximumSize(button.peer.getPreferredSize)
  }

  private[selection] val mainPanel = new BoxPanel(Orientation.Vertical):
    background = theme.background
    border = Swing.EmptyBorder(10, 40, 10, 40)

    Seq(
      titleLabel,
      Swing.VStrut(16),
      playerCountRow,
      Swing.VStrut(10),
      playerNamePanel.component,
      Swing.VGlue,
      startButton,
      Swing.VStrut(6),
      backButton
    ).foreach { component =>
      component.peer.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT)
      peer.add(component.peer)
    }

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

        gameSetup.createPlayers(names) match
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
