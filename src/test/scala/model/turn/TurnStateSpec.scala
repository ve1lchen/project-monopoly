package model.turn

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

import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

class TurnStateSpec extends AnyWordSpec with Matchers:
  private given eventHandler: EventHandler = EventHandler()

  private def initialState: GameState =
    GameState(
      Vector(
        Player("Alice", id = 0),
        Player("Renee", id = 1)
      )
    )

  "AwaitingRollState" should:

    "allow rolling dice" in:
      val state  = initialState
      val result = AwaitingRollState.roll(state, (2, 3))

      result shouldBe defined
      result.get.turnState shouldBe AwaitingActionState
      result.get.getCurrentPlayer.position shouldBe 5
      result.get.lastRoll shouldBe Some((0, (2, 3)))

    "reject rolling when the game is over" in:
      AwaitingRollState.roll(
        initialState.copy(isGameOver = true),
        (2, 3)
      ) shouldBe None

    "reject rolling for a bankrupt current player" in:
      val state = initialState.copy(
        players = initialState.players.updated(
          0,
          Player("Alice", isBankrupt = true, id = 0)
        )
      )

      AwaitingRollState.roll(state, (2, 3)) shouldBe None

    "move to the next player when no previous roll exists" in:
      val state = initialState.copy(
        turnState = AwaitingRollState,
        lastRoll = None
      )

      val result = AwaitingRollState.undoEndTurn(state)

      result shouldBe defined
      result.get.currentPlayerIndex shouldBe 1

    "restore the same player when undoing the end of a double turn" in:
      val state = initialState.copy(
        turnState = AwaitingRollState,
        lastRoll = Some((0, (4, 4)))
      )

      val result = AwaitingRollState.undoEndTurn(state)

      result.map(_.currentPlayerIndex) shouldBe Some(0)
      result.map(_.turnState) shouldBe Some(AwaitingActionState)

    "restore the previous player when undoing the end of a regular turn" in:
      val state = initialState.copy(
        currentPlayerIndex = 1,
        turnState = AwaitingRollState,
        lastRoll = Some((0, (4, 3)))
      )

      val result = AwaitingRollState.undoEndTurn(state)

      result.map(_.currentPlayerIndex) shouldBe Some(0)
      result.map(_.turnState) shouldBe Some(AwaitingActionState)

    "reject ending the turn" in:
      AwaitingRollState.endTurn(initialState) shouldBe None

    "reject undoing the roll" in:
      AwaitingRollState.undoRoll(initialState, (1, 1)) shouldBe None

  "AwaitingActionState" should:

    "reject rolling dice" in:
      val state = initialState.copy(turnState = AwaitingActionState)

      AwaitingActionState.roll(
        state,
        (2, 3)
      ) shouldBe None

    "allow ending the turn" in:
      val state = initialState.copy(
        turnState = AwaitingActionState,
        lastRoll = Some((0, (2, 3)))
      )

      val result = AwaitingActionState.endTurn(state)

      result shouldBe defined
      result.get.currentPlayerIndex shouldBe 1
      result.get.turnState shouldBe AwaitingRollState

    "grant an extra turn after doubles" in:
      val state = initialState.copy(
        turnState = AwaitingActionState,
        lastRoll = Some((0, (3, 3)))
      )

      val result = AwaitingActionState.endTurn(state)

      result shouldBe defined
      result.get.currentPlayerIndex shouldBe 0
      result.get.turnState shouldBe AwaitingRollState

    "reject ending the turn when the game is over" in:
      val state = initialState.copy(
        isGameOver = true,
        turnState = AwaitingActionState
      )

      AwaitingActionState.endTurn(state) shouldBe None

    "move to the next player when no previous roll exists" in:
      val state = initialState.copy(
        turnState = AwaitingActionState,
        lastRoll = None
      )

      val result = AwaitingActionState.endTurn(state)

      result shouldBe defined
      result.get.currentPlayerIndex shouldBe 1

    "reject undoing the turn" in:
      AwaitingActionState.undoEndTurn(initialState) shouldBe None

    "undo a roll and wrap the player position around the board" in:
      val state = initialState.copy(
        players = initialState.players.updated(
          0,
          Player("Alice", position = 5, id = 0)
        ),
        turnState = AwaitingActionState,
        lastRoll = Some((0, (4, 3)))
      )

      val result = AwaitingActionState.undoRoll(state, (4, 3))

      result shouldBe defined
      result.get.players(0).position shouldBe 38
      result.get.players(1) shouldBe state.players(1)
      result.get.lastRoll shouldBe state.lastRoll
      result.get.turnState shouldBe AwaitingRollState
      state.players(0).position shouldBe 5
