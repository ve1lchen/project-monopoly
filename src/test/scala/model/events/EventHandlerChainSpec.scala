package model.events

import model.board.{Board, ChestField, StartField}
import model.data.Player
import model.events.impl.EventHandlerChain
import model.state.State
import model.state.impl.GameState
import org.scalamock.scalatest.MockFactory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class EventHandlerChainSpec extends AnyWordSpec with Matchers with MockFactory:

  private val state = GameState(players = Vector(Player("Alice", id = 1)))

  "EventHandlerChain" should:
    "provide the standard handler chain as a singleton" in:
      (EventHandler() eq EventHandlerChain) shouldBe true

    "handle events through the first handler that returns a state" in:
      val handledState = state.copy(isGameOver = true)
      val first        = mock[EventHandler]
      val second       = mock[EventHandler]
      val third        = mock[EventHandler]

      inSequence {
        first.handle.expects(ChestField, state).returning(None)
        second.handle.expects(ChestField, state).returning(Some(handledState))
      }
      third.handle.expects(*, *).never()

      val chain = EventHandlerChain(List(first, second, third))

      chain.handle(ChestField, state) shouldBe Some(handledState)

    "return None when no handler handles the event" in:
      val first  = mock[EventHandler]
      val second = mock[EventHandler]

      inSequence {
        first.handle.expects(ChestField, state).returning(None)
        second.handle.expects(ChestField, state).returning(None)
      }

      val chain = EventHandlerChain(List(first, second))

      chain.handle(ChestField, state) shouldBe None

    "be injectable into game state" in:
      val injectedHandler = mock[EventHandler]
      val gameState       = State(
        players = Vector(Player("Alice", id = 1)),
        board = Board(Vector(StartField(1), ChestField))
      )
      injectedHandler.handle.expects(*, *).returning(Some(gameState))

      gameState.movePlayer((0, 1))(using injectedHandler)
