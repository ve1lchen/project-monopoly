package model.command

import configuration.DefaultConfiguration.given
import controller.Controller
import model.data.Player
import model.dice.FixedDice
import model.events.EventHandler
import model.state.State
import model.turn.{AwaitingActionState, AwaitingRollState}
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

class EndTurnCommandSpec extends AnyWordSpec with Matchers:
  private given eventHandler: EventHandler = EventHandler()

  "EndTurnCommand" should:
    "end the current player's turn" in:
      val state = State(
        players = Vector(Player("Alice"), Player("Renee")),
        turnState = AwaitingActionState
      )
      val controller = Controller(state, new FixedDice((2, 3)))

      controller.endTurn()

      controller.getState.currentPlayerIndex shouldBe 1
      controller.getState.turnState shouldBe AwaitingRollState
