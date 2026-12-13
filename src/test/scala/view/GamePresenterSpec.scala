package view

import controller.GameController
import model.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class GamePresenterSpec extends AnyWordSpec with Matchers:

  "GamePresenter" should:
    "send current state to each renderer and stop observing after shutdown" in:
      val controller = GameController(
        GameState(Vector(Player("Alice", id = 0), Player("Renee", id = 1))),
        FixedDice((2, 3))
      )
      val boardRenderer = RecordingStateRenderer()
      val playerRenderer = RecordingStateRenderer()
      val presenter = GamePresenter(
        controller,
        CompositeRenderer(Seq(boardRenderer, playerRenderer))
      )

      presenter.start()
      boardRenderer.states shouldBe Vector(controller.getViewState)
      playerRenderer.states shouldBe boardRenderer.states

      controller.rollDice()

      boardRenderer.states.last.gameState.lastRoll shouldBe Some((0, (2, 3)))
      playerRenderer.states shouldBe boardRenderer.states

      presenter.stop()
      controller.endTurn()

      boardRenderer.states.size shouldBe 2
      playerRenderer.states shouldBe boardRenderer.states