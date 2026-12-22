package view

import configuration.DefaultConfiguration.given
import view.impl.*

import controller.Controller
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
import org.scalamock.scalatest.MockFactory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import javax.swing.SwingUtilities
import scala.collection.mutable.ArrayBuffer

class GamePresenterSpec extends AnyWordSpec with Matchers with MockFactory:
  given Dice                               = Dice()
  private given eventHandler: EventHandler = EventHandler()

  "GamePresenter" should:
    "send current state to each renderer and stop observing after shutdown" in:
      val controller = Controller(
        State(Vector(Player("Alice", id = 0), Player("Renee", id = 1))),
        FixedDice((2, 3))
      )
      val boardRenderer  = RecordingStateRenderer()
      val playerRenderer = RecordingStateRenderer()
      val presenter      = GamePresenter(
        controller,
        CompositeRenderer(Seq(boardRenderer, playerRenderer)),
        ImmediateScheduler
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

    "skip queued refreshes before startup and after shutdown" in:
      val controller = Controller(
        State(Vector(Player("Alice", id = 0), Player("Renee", id = 1)))
      )
      val renderer  = RecordingStateRenderer()
      val scheduled = ArrayBuffer.empty[() => Unit]
      val scheduler = mock[UiScheduler]
      val enqueue   = (task: () => Unit) =>
        scheduled += task
        ()
      inSequence {
        scheduler.execute.expects(*).onCall(enqueue).once()
        scheduler.execute.expects(*).onCall(enqueue).once()
        scheduler.execute.expects(*).onCall(enqueue).once()
      }
      val presenter = GamePresenter(controller, renderer, scheduler)

      presenter.update()
      scheduled.remove(0)()
      renderer.states shouldBe empty

      presenter.start()
      scheduled.remove(0)()
      renderer.states shouldBe Vector(controller.getViewState)

      presenter.stop()
      presenter.update()
      scheduled.remove(0)()
      renderer.states should have size 1

    "preserve an initial render failure and suppress observer cleanup failures" in:
      val renderError  = new IllegalStateException("render failed")
      val cleanupError = new IllegalArgumentException("observer cleanup failed")
      val viewState    = Controller(
        State(Vector(Player("Alice", id = 0), Player("Renee", id = 1)))
      ).getViewState
      val controller = mock[Controller]
      val renderer   = mock[StateRenderer]
      inSequence {
        controller.addObserver.expects(*).once()
        (() => controller.getViewState).expects().returning(viewState).once()
        renderer.render.expects(viewState).once().throws(renderError)
        controller.removeObserver.expects(*).once().throws(cleanupError)
      }

      val presenter = GamePresenter(controller, renderer, ImmediateScheduler)

      val thrown = intercept[IllegalStateException]:
        presenter.start()

      thrown shouldBe renderError
      thrown.getSuppressed.toSeq shouldBe Seq(cleanupError)

    "remove itself from the controller when initial rendering fails" in:
      val controller = Controller(
        State(Vector(Player("Alice", id = 0), Player("Renee", id = 1))),
        FixedDice((2, 3))
      )
      val renderError = new IllegalStateException("render failed")
      val renderer    = mock[StateRenderer]
      renderer.render.expects(*).once().throws(renderError)
      val presenter = GamePresenter(controller, renderer, ImmediateScheduler)

      intercept[IllegalStateException]:
        presenter.start()

      controller.rollDice()

    "schedule Swing updates on the event dispatch thread" in:
      val completed        = new CountDownLatch(1)
      var ranOnEventThread = false

      SwingScheduler.execute(() =>
        ranOnEventThread = SwingUtilities.isEventDispatchThread
        completed.countDown()
      )

      completed.await(5, TimeUnit.SECONDS) shouldBe true
      ranOnEventThread shouldBe true
