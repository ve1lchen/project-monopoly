package model.events

import model.board.*
import model.command.*
import model.data.*
import model.dice.*
import model.economy.*
import model.events.*
import model.setup.*
import model.state.*
import model.turn.*
import model.undo.*
import model.events.ChestHandler
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class ChestEventSpec extends AnyWordSpec with Matchers:

  private def initialState: GameState =
    GameState(
      players = Vector(
        Player("Alice", id = 1),
        Player("Bob", id = 2)
      )
    )

  "ChestHandler" should:

    "handle ChestField" in:
      val handler = ChestHandler()
      val state   = initialState

      val result = handler.handle(ChestField, state)

      result shouldBe Some(state)

    "not handle ChanceField" in:
      val handler = ChestHandler()

      val result = handler.handle(ChanceField, initialState)

      result shouldBe None

    "not handle unrelated fields" in:
      val handler = ChestHandler()

      val result = handler.handle(StartField(1), initialState)

      result shouldBe None

    "preserve the game state when handling ChestField" in:
      val handler = ChestHandler()
      val state   = initialState

      val result = handler.handle(ChestField, state)

      result.get shouldBe state
