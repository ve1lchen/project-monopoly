package model.command

import configuration.DefaultConfiguration.given
import controller.Controller
import model.data.Player
import model.dice.FixedDice
import model.events.EventHandler
import model.state.State
import org.scalatest.wordspec.AnyWordSpec
import org.scalatest.matchers.should.Matchers

class RollDiceCommandSpec extends AnyWordSpec with Matchers:
  private given eventHandler: EventHandler = EventHandler()

  "RollDiceCommand" should:
    "execute a dice roll through the controller" in:
      val dice  = new FixedDice((2, 3))
      val state = State(
        players = Vector(Player("Alice", id = 0), Player("Renee", id = 1))
      )
      val controller = Controller(state, dice)

      controller.rollDice()

      controller.getState.players.head.position shouldBe 5
