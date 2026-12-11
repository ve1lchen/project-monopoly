package controller.command

import controller.GameController
import model.{FixedDice, GameState, Player, PropertyField, StandardBoard, UndoManager}
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

class BuyPropertyCommandSpec extends AnyWordSpec with Matchers:

  "BuyPropertyCommand" should:
    "execute without changing the state when the current field cannot be purchased" in:
      val state = GameState(
        players = Vector(Player("Alice", id = 0), Player("Bob", id = 1))
      )
      val controller = GameController(state, new FixedDice((2, 3)))
      val command    = BuyPropertyCommand(controller)

      command.execute()

      controller.getState shouldBe state

    "buy property for the correct player when players are equal" in:
      val player = Player("Anne", position = 1)
      val state  = GameState(Vector(player, player), currentPlayerIndex = 1)

      val controller = GameController(state)
      val command    = BuyPropertyCommand(controller)

      command.execute()

      val players = controller.getState.players

      players(0).money shouldBe player.money
      players(1).money shouldBe player.money -
        StandardBoard.get(1).asInstanceOf[PropertyField].price

    "restore the complete game state on undo and redo" in:
      val initialState = GameState(
        players = Vector(
          Player("Alice", position = 1, id = 0),
          Player("Bob", id = 1)
        )
      )

      val manager    = UndoManager()
      val controller = GameController(initialState, undoManager = manager)

      manager.doStep(BuyPropertyCommand(controller))
      val purchasedState = controller.getState

      purchasedState should not be initialState
      manager.canUndo shouldBe true

      manager.undoStep()
      controller.getState shouldBe initialState

      manager.redoStep()
      controller.getState shouldBe purchasedState

    "not record a failed repeated purchase" in:
      val initialState = GameState(
        players = Vector(
          Player("Alice", position = 1, id = 0),
          Player("Bob", id = 1)
        )
      )

      val manager    = UndoManager()
      val controller = GameController(initialState, undoManager = manager)

      manager.doStep(BuyPropertyCommand(controller))
      manager.doStep(BuyPropertyCommand(controller))

      manager.undoStep()

      controller.getState shouldBe initialState
      manager.canUndo shouldBe false
