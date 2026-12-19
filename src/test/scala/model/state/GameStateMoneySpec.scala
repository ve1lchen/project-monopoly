package model.state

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

class GameStateMoneySpec extends AnyWordSpec with Matchers:

  private def initialState: GameState =
    GameState(
      players = Vector(
        Player("Alice", money = 1500, id = 1),
        Player("Bob", money = 1500, id = 2)
      )
    )

  "GameState.creditPlayer" should:

    "increase the balance of the specified player" in:
      val result = initialState.creditPlayer(1, 200)

      result.players(0).money shouldBe 1700
      result.players(1).money shouldBe 1500

    "ignore an unknown player" in:
      val state = initialState

      state.creditPlayer(99, 200) shouldBe state

    "reject negative amounts" in:
      intercept[IllegalArgumentException]:
        initialState.creditPlayer(1, -100)

  "GameState.debitPlayer" should:

    "decrease the balance of the specified player" in:
      val result = initialState.debitPlayer(1, 200)

      result.players(0).money shouldBe 1300
      result.players(1).money shouldBe 1500

    "ignore an unknown player" in:
      val state = initialState

      state.debitPlayer(99, 200) shouldBe state

    "reject negative amounts" in:
      intercept[IllegalArgumentException]:
        initialState.debitPlayer(1, -100)

  "GameState.transferMoney" should:

    "transfer money between two players" in:
      val result = initialState.transferMoney(1, 2, 100)

      result.players(0).money shouldBe 1400
      result.players(1).money shouldBe 1600

    "preserve the total amount of money" in:
      val state  = initialState
      val result = state.transferMoney(1, 2, 100)

      result.players.map(_.money).sum shouldBe
        state.players.map(_.money).sum

    "preserve the original game state" in:
      val state  = initialState
      val result = state.transferMoney(1, 2, 100)

      state.players(0).money shouldBe 1500
      state.players(1).money shouldBe 1500
      result should not be state

    "ignore transfers to the same player" in:
      val state = initialState

      state.transferMoney(1, 1, 100) shouldBe state

    "ignore transfers from an unknown player" in:
      val state = initialState

      state.transferMoney(99, 2, 100) shouldBe state

    "ignore transfers to an unknown player" in:
      val state = initialState

      state.transferMoney(1, 99, 100) shouldBe state

    "reject negative amounts" in:
      intercept[IllegalArgumentException]:
        initialState.transferMoney(1, 2, -100)

  "Zero amount operations" should:

    "allow crediting zero money" in:
      val state = initialState
      state.creditPlayer(1, 0) shouldBe state

    "allow debiting zero money" in:
      val state = initialState
      state.debitPlayer(1, 0) shouldBe state

    "allow transferring zero money" in:
      val state = initialState
      state.transferMoney(1, 2, 0) shouldBe state

  "Exact balance payments" should:

    "allow paying the entire balance without bankruptcy" in:
      val result = initialState.debitPlayer(1, 1500)

      result.players(0).money shouldBe 0
      result.players(0).isBankrupt shouldBe false
      result.players(1).money shouldBe 1500
      result.isGameOver shouldBe false
