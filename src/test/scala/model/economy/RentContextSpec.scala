package model.economy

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

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class RentContextSpec extends AnyWordSpec with Matchers:

  "RentContext" should:

    "return an empty context for a player without properties" in:
      val state = GameState(
        players = Vector(Player("Alice", id = 1))
      )

      state.getRentContext(1) shouldBe RentContext()

    "count owned stations and utilities" in:
      val state = GameState(
        players = Vector(Player("Alice", id = 1)),
        propertyMap = Map(5 -> 1, 15 -> 1, 12 -> 1)
      )

      state.getRentContext(1) shouldBe RentContext(2, 1)

    "distinguish properties owned by different players" in:
      val state = GameState(
        players = Vector(
          Player("Alice", id = 1),
          Player("Bob", id = 2)
        ),
        propertyMap = Map(5 -> 1, 15 -> 2, 12 -> 2)
      )

      state.getRentContext(1) shouldBe RentContext(1, 0)
      state.getRentContext(2) shouldBe RentContext(1, 1)

    "ignore properties that are neither stations nor utilities" in:
      val state = GameState(
        players = Vector(Player("Alice", id = 1)),
        propertyMap = Map(1 -> 1)
      )

      state.getRentContext(1) shouldBe RentContext()

    "update the context after acquiring a property" in:
      val state = GameState(
        players = Vector(Player("Alice", id = 1))
      )

      state.getRentContext(1) shouldBe RentContext()

      val updated = state.updatePropertyMap(5, 1)

      updated.getRentContext(1) shouldBe RentContext(1, 0)
      state.getRentContext(1) shouldBe RentContext()

    "update the context after removing a property" in:
      val state = GameState(
        players = Vector(Player("Alice", id = 1)),
        propertyMap = Map(5 -> 1)
      )

      state.getRentContext(1) shouldBe RentContext(1, 0)

      val updated = state.removePropertyMap(5)

      updated.getRentContext(1) shouldBe RentContext()
      state.getRentContext(1) shouldBe RentContext(1, 0)
