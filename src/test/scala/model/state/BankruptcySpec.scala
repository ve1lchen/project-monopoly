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

class BankruptcySpec extends AnyWordSpec with Matchers:
  private given eventHandler: EventHandler = EventHandler()

  private def initialState: GameState =
    GameState(
      players = Vector(
        Player("Alice", money = 100, id = 1),
        Player("Bob", money = 1500, id = 2)
      ),
      propertyMap = Map(5 -> 1, 3 -> 2, 6 -> 1),
      levels = Map(6 -> DevelopmentLevel.OneHouse)
    )

  "Bankruptcy" should:

    "not bankrupt a player who can pay the full amount" in:
      val result = initialState.transferMoney(1, 2, 50)

      result.players(0).money shouldBe 50
      result.players(0).isBankrupt shouldBe false
      result.players(1).money shouldBe 1550

    "not bankrupt a player when the balance equals the debt" in:
      val result = initialState.transferMoney(1, 2, 100)

      result.players(0).money shouldBe 0
      result.players(0).isBankrupt shouldBe false
      result.players(1).money shouldBe 1600
      result.isGameOver shouldBe false

    "bankrupt a player who cannot pay rent" in:
      val result = initialState.transferMoney(1, 2, 450)

      result.players(0).money shouldBe 0
      result.players(0).isBankrupt shouldBe true
      result.players(1).money shouldBe 1600

    "transfer properties to the creditor" in:
      val result = initialState.transferMoney(1, 2, 450)

      result.propertyMap shouldBe Map(
        5 -> 2,
        3 -> 2,
        6 -> 2
      )

    "preserve development levels when transferring properties" in:
      val result = initialState.transferMoney(1, 2, 450)

      result.levels shouldBe Map(
        6 -> DevelopmentLevel.OneHouse
      )

    "update rent contexts after bankruptcy" in:
      val result = initialState.transferMoney(1, 2, 450)

      result.getRentContext(1) shouldBe RentContext()
      result.getRentContext(2) shouldBe RentContext(1, 0)

    "release properties when bankrupting against the bank" in:
      val result = initialState.debitPlayer(1, 200)

      result.players(0).money shouldBe 0
      result.players(0).isBankrupt shouldBe true
      result.players(1).money shouldBe 1500
      result.propertyMap shouldBe Map(3 -> 2)
      result.levels shouldBe Map.empty

    "end the game when only one active player remains" in:
      val result = initialState.transferMoney(1, 2, 450)

      result.isGameOver shouldBe true

    "continue the game when multiple active players remain" in:
      val state = initialState.copy(
        players = initialState.players :+
          Player("Charlie", id = 3)
      )

      val result = state.transferMoney(1, 2, 450)

      result.isGameOver shouldBe false

    "ignore transfers from a bankrupt player" in:
      val state = initialState.transferMoney(1, 2, 450)

      state.transferMoney(1, 2, 50) shouldBe state

    "ignore transfers to a bankrupt player" in:
      val state = initialState.transferMoney(1, 2, 450)

      state.transferMoney(2, 1, 50) shouldBe state

    "trigger bankruptcy when landing on an expensive property" in:
      val state = initialState.copy(
        levels = initialState.levels.updated(
          3,
          DevelopmentLevel.Hotel
        )
      )

      val result = state.movePlayer((1, 2))

      result.players(0).isBankrupt shouldBe true
      result.players(0).money shouldBe 0
      result.players(1).money shouldBe 1600
      result.isGameOver shouldBe true

  "Turn management after bankruptcy" should:

    "skip a bankrupt player" in:
      val state = State(
        players = Vector(
          Player("Alice", id = 1),
          Player("Bob", id = 2, isBankrupt = true),
          Player("Charlie", id = 3)
        )
      )

      val result = state.nextTurn(false)

      result.currentPlayerIndex shouldBe 2
      result.getCurrentPlayer.name shouldBe "Charlie"

    "skip multiple bankrupt players" in:
      val state = State(
        players = Vector(
          Player("Alice", id = 1),
          Player("Bob", id = 2, isBankrupt = true),
          Player("Charlie", id = 3, isBankrupt = true),
          Player("David", id = 4)
        )
      )

      state.nextTurn(false).currentPlayerIndex shouldBe 3

    "wrap around and skip bankrupt players" in:
      val state = State(
        players = Vector(
          Player("Alice", id = 1, isBankrupt = true),
          Player("Bob", id = 2),
          Player("Charlie", id = 3)
        ),
        currentPlayerIndex = 2
      )

      state.nextTurn(false).currentPlayerIndex shouldBe 1

    "not grant an extra turn to a bankrupt player" in:
      val state = State(
        players = Vector(
          Player("Alice", id = 1, isBankrupt = true),
          Player("Bob", id = 2),
          Player("Charlie", id = 3)
        )
      )

      state.nextTurn(true).currentPlayerIndex shouldBe 1

    "grant an extra turn to an active player" in:
      val state = initialState

      state.nextTurn(true).currentPlayerIndex shouldBe 0

    "not advance the turn after game over" in:
      val state = initialState.transferMoney(1, 2, 450)

      state.isGameOver shouldBe true
      state.nextTurn(false) shouldBe state
      state.nextTurn(true) shouldBe state

    "reset the turn state after skipping a bankrupt player" in:
      val state = State(
        players = Vector(
          Player("Alice", id = 1),
          Player("Bob", id = 2, isBankrupt = true),
          Player("Charlie", id = 3)
        ),
        turnState = AwaitingActionState
      )

      val result = state.nextTurn(false)

      result.currentPlayerIndex shouldBe 2
      result.turnState shouldBe AwaitingRollState

  "Turn restrictions" should:

    "prevent a bankrupt player from rolling" in:
      val state = initialState.copy(
        players = initialState.players.updated(
          0,
          Player("Alice", money = 100, isBankrupt = true, id = 1)
        )
      )

      AwaitingRollState.roll(state, (2, 3)) shouldBe None

    "prevent rolling after game over" in:
      val state = initialState.copy(isGameOver = true)

      AwaitingRollState.roll(state, (2, 3)) shouldBe None

    "prevent ending the turn after game over" in:
      val state = initialState.copy(
        isGameOver = true,
        turnState = AwaitingActionState
      )

      AwaitingActionState.endTurn(state) shouldBe None

    "allow a bankrupt player to end the turn" in:
      val state = initialState.copy(
        players = Vector(
          Player("Alice", id = 1, isBankrupt = true),
          Player("Bob", id = 2),
          Player("Charlie", id = 3)
        ),
        turnState = AwaitingActionState,
        lastRoll = Some(0, (2, 2))
      )

      val result = AwaitingActionState.endTurn(state).get

      result.currentPlayerIndex shouldBe 1
      result.turnState shouldBe AwaitingRollState

    "Bankruptcy edge cases" should:

      "end the game when no active players remain" in:
        val state = initialState.copy(
          players = initialState.players.map(player =>
            Player(
              name = player.name,
              money = 0,
              position = player.position,
              inJail = player.inJail,
              onVacation = player.onVacation,
              isBankrupt = true,
              id = player.id
            )
          )
        )

        state.checkGameOver.isGameOver shouldBe true

      "preserve properties belonging to unrelated players" in:
        val state = initialState.copy(
          players = initialState.players :+
            Player("Charlie", id = 3),
          propertyMap = initialState.propertyMap +
            (15 -> 3)
        )

        val result = state.transferMoney(1, 2, 450)

        result.propertyMap shouldBe Map(
          5  -> 2,
          3  -> 2,
          6  -> 2,
          15 -> 3
        )

        result.players(2) shouldBe state.players(2)

      "ignore bankruptcy of an unknown player" in:
        val state = initialState

        state.bankruptPlayer(99) shouldBe state
