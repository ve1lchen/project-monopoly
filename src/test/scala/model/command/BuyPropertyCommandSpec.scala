package model.command

import controller.Controller
import model.board.*
import model.data.*
import model.dice.*
import model.economy.*
import model.events.*
import model.setup.*
import model.state.*
import model.turn.*
import model.undo.*
import model.command.BuyPropertyCommand
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class BuyPropertyCommandSpec extends AnyWordSpec with Matchers:

  "BuyPropertyCommand" should:
    "execute without changing the state when the current field cannot be purchased" in:
      val state = GameState(
        players = Vector(Player("Alice", id = 0), Player("Bob", id = 1))
      )

      BuyPropertyCommand().execute(state) shouldBe None

    "buy property for the correct player when players are equal" in:
      val player = Player("Anne", position = 1)
      val state  = GameState(Vector(player, player), currentPlayerIndex = 1)

      val players = BuyPropertyCommand().execute(state).get.players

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
      val controller = Controller(initialState, undoManager = manager)

      controller.buyProperty()
      val purchasedState = controller.getState

      purchasedState should not be initialState
      manager.canUndo shouldBe true

      controller.undo()
      controller.getState shouldBe initialState

      controller.redo()
      controller.getState shouldBe purchasedState

    "not record a failed repeated purchase" in:
      val initialState = GameState(
        players = Vector(
          Player("Alice", position = 1, id = 0),
          Player("Bob", id = 1)
        )
      )

      val manager    = UndoManager()
      val controller = Controller(initialState, undoManager = manager)

      controller.buyProperty()
      controller.buyProperty()

      controller.undo()

      controller.getState shouldBe initialState
      manager.canUndo shouldBe false
