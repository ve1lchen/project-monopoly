package view

import org.scalamock.scalatest.MockFactory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class LifecycleSpec extends AnyWordSpec with Matchers with MockFactory:

  "CompositeLifecycle" should:
    "start components in order, stop them in reverse order, and ignore repeated lifecycle calls" in:
      val first     = mock[Lifecycle]
      val second    = mock[Lifecycle]
      val lifecycle = CompositeLifecycle(Seq(first, second))

      inSequence {
        (() => first.start()).expects().once()
        (() => second.start()).expects().once()
        (() => second.stop()).expects().once()
        (() => first.stop()).expects().once()
      }

      lifecycle.start()
      lifecycle.start()
      lifecycle.stop()
      lifecycle.stop()

    "stop only started components and suppress cleanup failures when startup fails" in:
      val startupError = new IllegalStateException("startup failed")
      val cleanupError = new IllegalArgumentException("cleanup failed")
      val started      = mock[Lifecycle]
      val failing      = mock[Lifecycle]
      val unreached    = mock[Lifecycle]
      val lifecycle    = CompositeLifecycle(
        Seq(started, failing, unreached)
      )

      inSequence {
        (() => started.start()).expects().once()
        (() => failing.start()).expects().once().throws(startupError)
        (() => started.stop()).expects().once().throws(cleanupError)
      }
      (() => failing.stop()).expects().never()
      (() => unreached.start()).expects().never()
      (() => unreached.stop()).expects().never()

      val thrown = intercept[IllegalStateException]:
        lifecycle.start()

      thrown shouldBe startupError
      thrown.getSuppressed.toSeq shouldBe Seq(cleanupError)

    "continue stopping components and throw the first stop failure" in:
      val firstStopError = new IllegalArgumentException("first stop failed")
      val lastStopError  = new IllegalStateException("last stop failed")
      val first          = mock[Lifecycle]
      val last           = mock[Lifecycle]
      val lifecycle      = CompositeLifecycle(Seq(first, last))

      inSequence {
        (() => first.start()).expects().once()
        (() => last.start()).expects().once()
        (() => last.stop()).expects().once().throws(lastStopError)
        (() => first.stop()).expects().once().throws(firstStopError)
      }

      lifecycle.start()
      val thrown = intercept[IllegalStateException]:
        lifecycle.stop()

      thrown shouldBe lastStopError
      thrown.getSuppressed.toSeq shouldBe Seq(firstStopError)

      lifecycle.stop()
