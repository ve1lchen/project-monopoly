package view

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import scala.collection.mutable.ArrayBuffer

class LifecycleSpec extends AnyWordSpec with Matchers:

  private class RecordingLifecycle(
      name: String,
      events: ArrayBuffer[String],
      startupFailure: Option[Throwable] = None,
      shutdownFailure: Option[Throwable] = None
  ) extends ManagedLifecycle:

    override protected def doStart(): Unit =
      events += s"$name.start"
      startupFailure.foreach(error => throw error)

    override protected def doStop(): Unit =
      events += s"$name.stop"
      shutdownFailure.foreach(error => throw error)

  "CompositeLifecycle" should:
    "start components in order, stop them in reverse order, and ignore repeated lifecycle calls" in:
      val events    = ArrayBuffer.empty[String]
      val lifecycle = CompositeLifecycle(
        Seq(
          RecordingLifecycle("first", events),
          RecordingLifecycle("second", events)
        )
      )

      lifecycle.start()
      lifecycle.start()
      lifecycle.stop()
      lifecycle.stop()

      events.toVector shouldBe Vector(
        "first.start",
        "second.start",
        "second.stop",
        "first.stop"
      )

    "stop only started components and suppress cleanup failures when startup fails" in:
      val events       = ArrayBuffer.empty[String]
      val startupError = new IllegalStateException("startup failed")
      val cleanupError = new IllegalArgumentException("cleanup failed")
      val lifecycle    = CompositeLifecycle(
        Seq(
          RecordingLifecycle(
            "started",
            events,
            shutdownFailure = Some(cleanupError)
          ),
          RecordingLifecycle(
            "failing",
            events,
            startupFailure = Some(startupError)
          ),
          RecordingLifecycle("unreached", events)
        )
      )

      val thrown = intercept[IllegalStateException]:
        lifecycle.start()

      thrown shouldBe startupError
      thrown.getSuppressed.toSeq shouldBe Seq(cleanupError)
      events.toVector shouldBe Vector(
        "started.start",
        "failing.start",
        "started.stop"
      )

    "continue stopping components and throw the first stop failure" in:
      val events         = ArrayBuffer.empty[String]
      val firstStopError = new IllegalArgumentException("first stop failed")
      val lastStopError  = new IllegalStateException("last stop failed")
      val lifecycle      = CompositeLifecycle(
        Seq(
          RecordingLifecycle(
            "first",
            events,
            shutdownFailure = Some(firstStopError)
          ),
          RecordingLifecycle(
            "last",
            events,
            shutdownFailure = Some(lastStopError)
          )
        )
      )

      lifecycle.start()
      val thrown = intercept[IllegalStateException]:
        lifecycle.stop()

      thrown shouldBe lastStopError
      thrown.getSuppressed.toSeq shouldBe Seq(firstStopError)
      events.toVector shouldBe Vector(
        "first.start",
        "last.start",
        "last.stop",
        "first.stop"
      )

      lifecycle.stop()
      events.count(_.endsWith(".stop")) shouldBe 2
