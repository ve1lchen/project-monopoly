package view.application

import view.application.impl.*

import org.scalamock.scalatest.MockFactory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.Lifecycle

class ManagedSessionSpec extends AnyWordSpec with Matchers with MockFactory:

  private enum SessionState:
    case Created, Running, Completed, Stopped

  private class TestSession
      extends ManagedSession[Lifecycle, SessionState](
        SessionState.Created,
        SessionState.Running,
        SessionState.Stopped,
        state =>
          state == SessionState.Completed || state == SessionState.Stopped
      ):
    def complete(): Option[Vector[Lifecycle]] =
      terminateAs(SessionState.Completed)

    def terminate(state: SessionState): Option[Vector[Lifecycle]] =
      terminateAs(state)

    def isIn(state: SessionState): Boolean =
      isInState(state)

  "ManagedSession" should:
    "start newly attached components exactly once and stop detached and remaining components" in:
      val session    = new TestSession
      val first      = mock[Lifecycle]
      val second     = mock[Lifecycle]
      val unattached = mock[Lifecycle]

      inSequence {
        (() => first.start()).expects().once()
        (() => second.start()).expects().once()
        (() => second.stop()).expects().once()
        (() => first.stop()).expects().once()
      }
      (() => unattached.start()).expects().never()
      (() => unattached.stop()).expects().never()

      session.attach(first)
      session.attach(first)
      session.isRunning shouldBe false
      session.isTerminal shouldBe false
      session.isIn(SessionState.Created) shouldBe true

      session.start()
      session.start()
      session.isRunning shouldBe true
      session.attach(first)
      session.attach(second)
      session.detach(unattached)
      session.detach(second)
      session.detach(second)

      session.stop()
      session.stop()
      session.start()
      session.attach(unattached)

      session.isRunning shouldBe false
      session.isTerminal shouldBe true
      session.isIn(SessionState.Stopped) shouldBe true

    "return attached components once when explicitly completed" in:
      val session   = new TestSession
      val component = mock[Lifecycle]
      (() => component.start()).expects().never()
      (() => component.stop()).expects().never()

      session.attach(component)
      session.complete() shouldBe Some(Vector(component))
      session.complete() shouldBe None
      session.isTerminal shouldBe true
      session.isRunning shouldBe false
      session.isIn(SessionState.Completed) shouldBe true
      session.stop()

    "reject a non-terminal stopped state and a non-terminal termination target" in:
      val constructorError = intercept[IllegalArgumentException]:
        new ManagedSession[Lifecycle, SessionState](
          SessionState.Created,
          SessionState.Running,
          SessionState.Stopped,
          _ == SessionState.Completed
        ) {}

      constructorError.getMessage should include(
        "stopped state must be terminal"
      )

      val session          = new TestSession
      val terminationError = intercept[IllegalArgumentException]:
        session.terminate(SessionState.Running)

      terminationError.getMessage should include(
        "target state must be terminal"
      )
      session.isIn(SessionState.Created) shouldBe true
