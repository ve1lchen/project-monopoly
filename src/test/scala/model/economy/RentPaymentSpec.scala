package model.economy

import model.board.*
import model.command.*
import model.data.*
import model.dice.*
import model.economy.*
import model.events.*
import model.setup.*
import model.state.*
import model.state.impl.GameState
import model.turn.*
import model.undo.*

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class RentPaymentSpec extends AnyWordSpec with Matchers:
  private given eventHandler: EventHandler = EventHandler()

  private def initialState: GameState =
    GameState(
      players = Vector(
        Player("Alice", id = 1),
        Player("Bob", id = 2)
      )
    )

  "Rent payments" should:

    "transfer rent to the owner of a station" in:
      val state = initialState.copy(
        propertyMap = Map(5 -> 2)
      )

      val result = state.movePlayer((2, 3))

      result.players(0).money shouldBe 1475
      result.players(1).money shouldBe 1525

    "not charge rent for an unowned property" in:
      val result = initialState.movePlayer((2, 3))

      result.players(0).money shouldBe 1500
      result.players(1).money shouldBe 1500

    "not charge rent for an owned property of the current player" in:
      val state = initialState.copy(
        propertyMap = Map(5 -> 1)
      )

      val result = state.movePlayer((2, 3))

      result.players(0).money shouldBe 1500
      result.players(1).money shouldBe 1500

    "calculate station rent based on the owner's properties" in:
      val state = initialState.copy(
        propertyMap = Map(5 -> 2, 15 -> 2, 25 -> 1)
      )

      val result = state.movePlayer((2, 3))

      result.players(0).money shouldBe 1450
      result.players(1).money shouldBe 1550

    "charge 200 when the owner has all four stations" in:
      val state = initialState.copy(
        propertyMap = Map(
          5  -> 2,
          15 -> 2,
          25 -> 2,
          35 -> 2
        )
      )

      val result = state.movePlayer((2, 3))

      result.players(0).money shouldBe 1300
      result.players(1).money shouldBe 1700

    "calculate utility rent using the actual dice roll" in:
      val state = initialState.copy(
        propertyMap = Map(12 -> 2)
      )

      val result = state.movePlayer((6, 6))

      result.players(0).money shouldBe 1452
      result.players(1).money shouldBe 1548

    "apply a higher multiplier when the owner has both utilities" in:
      val state = initialState.copy(
        propertyMap = Map(12 -> 2, 28 -> 2)
      )

      val result = state.movePlayer((6, 6))

      result.players(0).money shouldBe 1380
      result.players(1).money shouldBe 1620

    "preserve the original state after paying rent" in:
      val state = initialState.copy(
        propertyMap = Map(5 -> 2)
      )

      val result = state.movePlayer((2, 3))

      state.players(0).money shouldBe 1500
      state.players(1).money shouldBe 1500

      result.players(0).money shouldBe 1475
      result.players(1).money shouldBe 1525

    "charge base street rent when no development level is stored" in:
      val state = initialState.copy(
        propertyMap = Map(3 -> 2)
      )

      val result = state.movePlayer((1, 2))

      result.players(0).money shouldBe 1496
      result.players(1).money shouldBe 1504

    "calculate street rent according to its development level" in:
      val rentTable = Vector(
        DevelopmentLevel.Undeveloped -> 4,
        DevelopmentLevel.OneHouse    -> 20,
        DevelopmentLevel.TwoHouses   -> 60,
        DevelopmentLevel.ThreeHouses -> 180,
        DevelopmentLevel.FourHouses  -> 320,
        DevelopmentLevel.Hotel       -> 450
      )

      for (level, rent) <- rentTable do
        val state = initialState.copy(
          propertyMap = Map(3 -> 2),
          levels = Map(3 -> level)
        )

        val result = state.movePlayer((1, 2))

        result.players(0).money shouldBe (1500 - rent)
        result.players(1).money shouldBe (1500 + rent)

    "not charge rent for passing an owned street" in:
      val state = initialState.copy(
        propertyMap = Map(3 -> 2),
        levels = Map(3 -> DevelopmentLevel.Hotel)
      )

      val result = state.movePlayer((2, 3))

      result.players(0).money shouldBe 1500
      result.players(1).money shouldBe 1500
