package view.gui.gameplay

import configuration.DefaultConfiguration.given
import view.gui.gameplay.impl.*

import controller.Controller
import model.board.*
import model.command.*
import model.data.*
import model.dice.*
import model.economy.*
import model.events.*
import model.state.*
import model.turn.*
import model.undo.*
import org.scalamock.scalatest.MockFactory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.gui.theme.GUITheme
import view.{Command, CommandHandler}

import java.awt.Dimension

class GameActionPanelSpec extends AnyWordSpec with Matchers with MockFactory:
  private given eventHandler: EventHandler = EventHandler()

  private def newController(): Controller =
    Controller(
      State(Vector(Player("Alice", id = 0), Player("Renee", id = 1))),
      FixedDice((2, 3))
    )

  private val commands = Vector[Command](
    Command.Roll,
    Command.Buy,
    Command.EndTurn,
    Command.Undo,
    Command.Redo
  )

  "GameActionPanel" should:
    "label each command button" in:
      val panel = GameActionPanel((command: Command) => None)

    "style action buttons with consistent colors and sizing" in:
      val panel = GameActionPanel((_: Command) => None)
      val colors: Map[Command, java.awt.Color] = Map(
        Command.Roll    -> GUITheme.standard.accent,
        Command.Buy     -> GUITheme.standard.secondary,
        Command.EndTurn -> GUITheme.standard.actionTeal,
        Command.Undo    -> GUITheme.standard.actionNeutral,
        Command.Redo    -> GUITheme.standard.actionNeutral
      )

      panel.buttons.foreach { case (command, button) =>
        button.background shouldBe colors(command)
        button.foreground shouldBe GUITheme.standard.ink
        button.font shouldBe GUITheme.standard.buttonFont
        button.preferredSize shouldBe new Dimension(130, 40)
      }

      panel.buttons.view.mapValues(_.text).toMap shouldBe Map(
        Command.Roll    -> "Roll dice",
        Command.Buy     -> "Buy property",
        Command.EndTurn -> "End turn",
        Command.Undo    -> "Undo",
        Command.Redo    -> "Redo"
      )

    "show the complete Buy property label at the side-panel width" in:
      val panel = GameActionPanel((_: Command) => None)
      panel.peer.setSize(new Dimension(292, panel.preferredSize.height))
      panel.peer.doLayout()

      val buyButton = panel.buttons(Command.Buy).peer
      val textWidth = buyButton
        .getFontMetrics(buyButton.getFont)
        .stringWidth(buyButton.getText)
      val availableTextWidth =
        buyButton.getWidth - buyButton.getInsets.left - buyButton.getInsets.right

      buyButton.getWidth should be >= 200
      textWidth should be <= availableTextWidth

    "keep every action button within the available side-panel height" in:
      val panel         = GameActionPanel((_: Command) => None)
      val availableSize = new Dimension(292, panel.preferredSize.height)

      panel.peer.setSize(availableSize)
      panel.peer.doLayout()

      panel.buttons.values.foreach { button =>
        button.peer.getX should be >= 0
        button.peer.getY should be >= 0
        button.peer.getX + button.peer.getWidth should be <= panel.peer.getWidth
        button.peer.getY + button.peer.getHeight should be <= panel.peer.getHeight
      }

    "dispatch commands through the CommandHandler abstraction" in:
      val commandHandler = mock[CommandHandler]
      inSequence {
        commands.foreach: command =>
          commandHandler.execute.expects(command).returning(None).once()
      }
      val panel = GameActionPanel(commandHandler)

      commands.foreach(command => panel.buttons(command).peer.doClick())

    "bind each button to its command" in:
      val controller = newController()
      val panel      = GameActionPanel(CommandHandler(controller))

      panel.render(controller.getViewState)
      panel.buttons(Command.Roll).peer.doClick()
      controller.getState.lastRoll shouldBe Some((0, (2, 3)))

      panel.render(controller.getViewState)
      panel.buttons(Command.Buy).peer.doClick()
      controller.getState.propertyMap shouldBe Map(5 -> 0)

      panel.render(controller.getViewState)
      panel.buttons(Command.EndTurn).peer.doClick()
      controller.getState.currentPlayerIndex shouldBe 1

      panel.render(controller.getViewState)
      panel.buttons(Command.Undo).peer.doClick()
      controller.getState.currentPlayerIndex shouldBe 0

      panel.render(controller.getViewState)
      panel.buttons(Command.Redo).peer.doClick()
      controller.getState.currentPlayerIndex shouldBe 1

    "show feedback when a property purchase is rejected" in:
      val controller = newController()
      val panel      = GameActionPanel(CommandHandler(controller))

      panel.buttons(Command.Buy).enabled = true
      panel.buttons(Command.Buy).peer.doClick()

      panel.statusLabel.text shouldBe "This space cannot be purchased."

    "enable controls from the current view state" in:
      val controller = newController()
      val panel      = GameActionPanel(CommandHandler(controller))

      panel.render(controller.getViewState)

      panel.buttons(Command.Roll).enabled shouldBe true
      panel.buttons(Command.Buy).enabled shouldBe false
      panel.buttons(Command.EndTurn).enabled shouldBe false
      panel.buttons(Command.Undo).enabled shouldBe false
      panel.buttons(Command.Redo).enabled shouldBe false

      controller.rollDice()
      panel.render(controller.getViewState)

      panel.buttons(Command.Roll).enabled shouldBe false
      panel.buttons(Command.Buy).enabled shouldBe true
      panel.buttons(Command.EndTurn).enabled shouldBe true
      panel.buttons(Command.Undo).enabled shouldBe false

      controller.endTurn()
      panel.render(controller.getViewState)

      panel.buttons(Command.Roll).enabled shouldBe true
      panel.buttons(Command.Buy).enabled shouldBe false
      panel.buttons(Command.EndTurn).enabled shouldBe false
      panel.buttons(Command.Undo).enabled shouldBe true
      panel.buttons(Command.Redo).enabled shouldBe false

      controller.undo()
      panel.render(controller.getViewState)

      panel.buttons(Command.Undo).enabled shouldBe false
      panel.buttons(Command.Redo).enabled shouldBe true

    "visually distinguish enabled actions from disabled actions" in:
      val controller = newController()
      val panel      = GameActionPanel(CommandHandler(controller))

      panel.render(controller.getViewState)

      panel.buttons(Command.Roll).background shouldBe GUITheme.standard.accent
      panel.buttons(Command.Roll).foreground shouldBe GUITheme.standard.ink
      panel
        .buttons(Command.Buy)
        .background shouldBe GUITheme.standard.actionDisabled
      panel
        .buttons(Command.Buy)
        .foreground shouldBe GUITheme.standard.actionDisabledText
      javax.swing.UIManager.getColor(
        "Button.disabledText"
      ) shouldBe GUITheme.standard.actionDisabledText
