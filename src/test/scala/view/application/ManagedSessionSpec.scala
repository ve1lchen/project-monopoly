package view.application

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.Lifecycle

import scala.collection.mutable.ArrayBuffer

class ManagedSessionSpec extends AnyWordSpec with Matchers:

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

  private class RecordingLifecycle(name: String, events: ArrayBuffer[String])
      extends Lifecycle:
    override def start(): Unit =
      events += s"$name.start"

    override def stop(): Unit =
      events += s"$name.stop"

  "ManagedSession" should:
    "start newly attached components exactly once and stop detached and remaining components" in:
      val events     = ArrayBuffer.empty[String]
      val session    = new TestSession
      val first      = new RecordingLifecycle("first", events)
      val second     = new RecordingLifecycle("second", events)
      val unattached = new RecordingLifecycle("unattached", events)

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
      events.toVector shouldBe Vector(
        "first.start",
        "second.start",
        "second.stop",
        "first.stop"
      )

    "return attached components once when explicitly completed" in:
      val session   = new TestSession
      val component =
        new RecordingLifecycle("selection", ArrayBuffer.empty[String])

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
