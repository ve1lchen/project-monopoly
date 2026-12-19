package model.events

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

import model.events.impl.GoToJailHandler
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class GoToJailEventSpec extends AnyWordSpec with Matchers:
  private given eventHandler: EventHandler = EventHandler()

  private val fields = Vector(
    StartField(1),
    JailField,
    StartField(2),
    JailField
  )

  private def initialState(position: Int = 0, otherPos: Int = 0): GameState =
    GameState(
      players = Vector(
        Player("Alice", position = position, id = 1),
        Player("Bob", position = otherPos, id = 2)
      )
    )

  "Go to jail event" should:

    "send a player to jail when landing on GoToJailField" in:
      val result = initialState(28).movePlayer((1, 1))

      result.players(0).position shouldBe result.board.fields.indexOf(JailField)
      result.players(0).inJail shouldBe true

    "not send a player to jail when passing GoToJailField" in:
      val result = initialState(28).movePlayer((1, 2))

      result.players(0).position shouldBe 31
      result.players(0).inJail shouldBe false

    "send only the current player to jail" in:
      val result = initialState(28).movePlayer((1, 1))

      result.players(0).inJail shouldBe true
      result.players(1).inJail shouldBe false

    "preserve the player's money when sending them to jail" in:
      val state  = initialState(28)
      val result = state.movePlayer((1, 1))

      result.players(0).money shouldBe state.players(0).money

    "send the correct player to jail when it is their turn" in:
      val state  = initialState(otherPos = 28).copy(currentPlayerIndex = 1)
      val result = state.movePlayer((1, 1))

      result.players(0).inJail shouldBe false
      result.players(1).inJail shouldBe true
      result.players(1).position shouldBe result.board.fields.indexOf(JailField)

    "not handle unrelated fields" in:
      val result = GoToJailHandler().handle(StartField(1), initialState())

      result shouldBe None

    "send the player to the first jail position" in:
      val state = initialState(28).copy(
        board = Board(fields = fields)
      )

      val result = GoToJailHandler().handle(GoToJailField, state)

      result.get.players(0).position shouldBe 1
