package view.gui.gameplay

import controller.GameController
import model.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.{Command, CommandHandler}

class GameActionPanelSpec extends AnyWordSpec with Matchers:

  private def newController(): GameController =
    GameController(
      GameState(Vector(Player("Alice", id = 0), Player("Renee", id = 1))),
      FixedDice((2, 3))
    )

  "GameActionPanel" should:
    "label each command button" in:
      val panel = GameActionPanel((command: Command) => ()
      )

      panel.buttons.view.mapValues(_.text).toMap shouldBe Map(
        Command.Roll -> "Roll dice",
        Command.Buy -> "Buy property",
        Command.EndTurn -> "End turn",
        Command.Undo -> "Undo",
        Command.Redo -> "Redo"
      )

    "dispatch commands through the CommandHandler abstraction" in:
      var dispatched = Vector.empty[Command]
      val commandHandler = new CommandHandler:
        override def execute(command: Command): Unit =
          dispatched :+= command
      val panel = GameActionPanel(commandHandler)

      Command.values.foreach(command => panel.buttons(command).peer.doClick())

      dispatched shouldBe Command.values.toVector

    "bind each button to its command" in:
      val controller = newController()
      val panel = GameActionPanel(CommandHandler(controller))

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

    "enable controls from the current view state" in:
      val controller = newController()
      val panel = GameActionPanel(CommandHandler(controller))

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