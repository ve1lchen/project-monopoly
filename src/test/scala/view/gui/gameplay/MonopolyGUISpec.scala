package view.gui.gameplay

import configuration.DefaultConfiguration.given
import controller.Controller
import model.data.Player
import model.state.State
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.gui.DelegatingGUITheme
import view.gui.theme.GUITheme

import java.awt.{Component, Container}
import javax.swing.{AbstractButton, JFrame, JLabel, JScrollPane, SwingUtilities}
import scala.swing.Swing

class MonopolyGUISpec extends AnyWordSpec with Matchers:

  "MonopolyGUI" should:
    "apply an injected theme throughout the gameplay window" in:
      val background = new java.awt.Color(1, 2, 3)
      given GUITheme = new DelegatingGUITheme(background)
      val gui = MonopolyGUI(Controller(State(Vector(Player("Alice", id = 0)))))

      componentsUnder(gui.frame.peer).exists(
        _.getBackground == background
      ) shouldBe true

    "show the game window with its title and configured size" in:
      val gui = MonopolyGUI(
        Controller(
          State(Vector(Player("Alice", id = 0), Player("Renee", id = 1)))
        )
      )
      gui.start()

      try
        Swing.onEDTWait {
          val frame = gui.frame.peer

          frame.isShowing shouldBe true
          frame.getTitle shouldBe "Monopoly"
          frame.getMinimumSize.width shouldBe 900
          componentsUnder(frame).exists(
            _.getBackground == GUITheme.standard.background
          ) shouldBe true
        }
      finally
        gui.stop()

    "show the complete standard board at the default window size" in:
      val gui = MonopolyGUI(
        Controller(State(Vector(Player("Alice", id = 0))))
      )
      gui.start()

      try
        Swing.onEDTWait {
          val frame = gui.frame.peer
          frame.setSize(1200, 800)
          frame.validate()

          val boardScrollPane = componentsUnder(frame).collectFirst {
            case pane: JScrollPane => pane
          }.get
          val board     = boardScrollPane.getViewport.getView
          val viewport  = boardScrollPane.getViewport.getExtentSize
          val boardSize = board.getPreferredSize

          viewport.width should be >= boardSize.width
          viewport.height should be >= boardSize.height
        }
      finally
        gui.stop()

    "use a minimum height that accommodates the configured player count" in:
      def minimumHeightFor(playerCount: Int): (Int, Int) =
        val players = Vector.tabulate(playerCount)(index =>
          Player(s"Player ${index + 1}", id = index)
        )
        val gui = MonopolyGUI(Controller(State(players)))
        gui.start()

        try
          var heights = (0, 0)
          Swing.onEDTWait {
            val frame = gui.frame.peer
            heights =
              (frame.getMinimumSize.height, requiredMinimumHeight(frame))
          }
          heights
        finally gui.stop()

      val (minimumForTwoPlayers, requiredForTwoPlayers)   = minimumHeightFor(2)
      val (minimumForFourPlayers, requiredForFourPlayers) = minimumHeightFor(4)

      minimumForTwoPlayers should be >= requiredForTwoPlayers
      minimumForFourPlayers should be > minimumForTwoPlayers
      minimumForFourPlayers should be >= requiredForFourPlayers

    "show every player row and action within the minimum-size window" in:
      val players =
        Vector.tabulate(4)(index => Player(s"Player ${index + 1}", id = index))
      val gui = MonopolyGUI(Controller(State(players)))
      gui.start()

      try
        Swing.onEDTWait {
          val frame = gui.frame.peer
          frame.setSize(frame.getMinimumSize)
          frame.validate()

          val components = componentsUnder(frame)
          val playerRows = components.collect {
            case label: JLabel
                if label.getText
                  .contains(" — ") && label.getText.contains("Space") =>
              label
          }
          val scrollPanes = components.collect { case pane: JScrollPane =>
            pane
          }
          val boardScrollPane = scrollPanes.head
          val playerList      = playerRows.head.getParent
          val actionLabels    =
            Set("Roll dice", "Buy property", "End turn", "Undo", "Redo")
          val buttons = components.collect {
            case button: AbstractButton
                if actionLabels.contains(button.getText) =>
              button
          }

          playerRows.size shouldBe 4
          scrollPanes.size shouldBe 1
          playerList.getHeight should be >= playerList.getPreferredSize.height
          playerRows.foreach { row =>
            row.isShowing shouldBe true
            row.getHeight should be > 0
            val rowBounds = SwingUtilities.convertRectangle(
              row.getParent,
              row.getBounds,
              playerList
            )
            rowBounds.y should be >= 0
            rowBounds.y + rowBounds.height should be <= playerList.getHeight
          }
          boardScrollPane.getVerticalScrollBar.getPreferredSize.width should be <= 8
          boardScrollPane.getHorizontalScrollBar.getPreferredSize.height should be <= 8
          buttons.map(_.getText).toSet shouldBe actionLabels
          buttons.foreach { button =>
            val bounds = SwingUtilities.convertRectangle(
              button.getParent,
              button.getBounds,
              frame.getContentPane
            )
            bounds.y should be >= 0
            bounds.y + bounds.height should be <= frame.getContentPane.getHeight
          }
        }
      finally
        gui.stop()

  private def componentsUnder(component: Component): Vector[Component] =
    component +: (component match
      case container: Container =>
        container.getComponents.toVector.flatMap(componentsUnder)
      case _ => Vector.empty)

  private def requiredMinimumHeight(frame: JFrame): Int =
    val components    = componentsUnder(frame)
    val playerHeading = components.collectFirst {
      case label: JLabel if label.getText == "Players" => label
    }.get
    val playerRow = components.collectFirst {
      case label: JLabel
          if label.getText.contains(" — ") && label.getText.contains("Space") =>
        label
    }.get
    val rollButton = components.collectFirst {
      case button: AbstractButton if button.getText == "Roll dice" => button
    }.get
    val playerList          = playerRow.getParent
    val playerPanel         = playerList.getParent
    val sidePanel           = playerPanel.getParent
    val contentInsets       = sidePanel.getParent.getInsets
    val sideInsets          = sidePanel.getInsets
    val playerInsets        = playerPanel.getInsets
    val frameInsets         = frame.getInsets
    val playerEntriesHeight =
      playerList.getComponents.map(_.getPreferredSize.height).sum

    playerHeading.getPreferredSize.height + playerEntriesHeight +
      playerInsets.top + playerInsets.bottom + rollButton.getParent.getPreferredSize.height +
      sideInsets.top + sideInsets.bottom +
      contentInsets.top + contentInsets.bottom +
      frameInsets.top + frameInsets.bottom
