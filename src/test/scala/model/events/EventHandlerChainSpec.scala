package model.events

import model.board.{Board, ChestField, Field, StartField}
import model.data.Player
import model.state.{GameState, State}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class EventHandlerChainSpec extends AnyWordSpec with Matchers:

  private val state = GameState(players = Vector(Player("Alice", id = 1)))

  private def handler(result: Option[State]): EventHandler =
    new EventHandler:
      override def handle(event: Field, state: State): Option[State] = result

  "EventHandlerChain" should:
    "provide the standard handler chain as a singleton" in:
      (EventHandler() eq EventHandlerChain) shouldBe true

    "handle events through the first handler that returns a state" in:
      val handledState = state.copy(isGameOver = true)
      val chain        = EventHandlerChain(
        List(handler(None), handler(Some(handledState)), handler(None))
      )

      chain.handle(ChestField, state) shouldBe Some(handledState)

    "return None when no handler handles the event" in:
      val chain = EventHandlerChain(List(handler(None), handler(None)))

      chain.handle(ChestField, state) shouldBe None

    "be injectable into game state" in:
      var handled         = false
      val injectedHandler = new EventHandler:
        override def handle(event: Field, state: State): Option[State] =
          handled = true
          Some(state)
      val gameState = GameState(
        players = Vector(Player("Alice", id = 1)),
        board = Board(Vector(StartField(1), ChestField))
      )

      gameState.movePlayer((0, 1), injectedHandler)

      handled shouldBe true
