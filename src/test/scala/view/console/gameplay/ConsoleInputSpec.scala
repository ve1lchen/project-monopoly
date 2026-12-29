package view.console.gameplay

import configuration.DefaultConfiguration.given
import view.console.gameplay.impl.*

import controller.Controller
import model.board.*
import model.command.*
import model.data.*
import model.dice.*
import model.economy.*
import model.events.*
import model.state.*
import model.turn.*
import model.undo.*
import org.scalamock.scalatest.MockFactory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.{Command, CommandHandler}

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import scala.collection.mutable.ArrayBuffer

class ConsoleInputSpec extends AnyWordSpec with Matchers with MockFactory:
  private given eventHandler: EventHandler = EventHandler()

  private def newController(): Controller =
    Controller(
      State(Vector(Player("Alice", id = 0), Player("Renee", id = 1))),
      new FixedDice((2, 3))
    )

  private def mockController(): Controller =
    val controller = mock[Controller]
    (() => controller.isGameOver)
      .expects()
      .returning(false)
      .anyNumberOfTimes()
    (() => controller.getState)
      .expects()
      .returning(
        State(Vector(Player("Alice", id = 0), Player("Renee", id = 1)))
      )
      .anyNumberOfTimes()
    controller

  "ConsoleCommandParser" should:
    "map every supported input to its command" in:
      List(
        "1" -> Command.Roll,
        "2" -> Command.Buy,
        "3" -> Command.EndTurn,
        "4" -> Command.Undo,
        "5" -> Command.Redo
      ).foreach: (input, command) =>
        ConsoleCommandParser.parse(input) shouldBe Some(command)

  "ConsoleInput" should:
    "ignore blank input and read commands on its named worker thread" in:
      val inputs         = Iterator("", "1", "0")
      val finished       = new CountDownLatch(1)
      val workerNames    = ArrayBuffer.empty[String]
      val commandHandler = mock[CommandHandler]
      commandHandler.execute.expects(Command.Roll).returning(None).once()
      val input = ConsoleInput(
        mockController(),
        commandHandler,
        () => finished.countDown(),
        () =>
          workerNames += Thread.currentThread().getName
          inputs.next()
      )

      input.start()
      finished.await(5, TimeUnit.SECONDS) shouldBe true
      input.awaitTermination()
      input.stop()

      workerNames should not be empty
      workerNames.distinct shouldBe Vector("Monopoly-Console")

    "dispatch commands through the injected CommandHandler interface" in:
      val controller     = mockController()
      val inputs         = Iterator("1", "0")
      val finished       = new CountDownLatch(1)
      val commandHandler = mock[CommandHandler]
      commandHandler.execute.expects(Command.Roll).returning(None).once()
      val input = ConsoleInput(
        controller,
        commandHandler,
        () => finished.countDown(),
        () => inputs.next()
      )

      input.start()
      finished.await(5, TimeUnit.SECONDS) shouldBe true
      input.awaitTermination()
      input.stop()

    "dispatch parsed commands and finish cleanly on exit" in:
      val controller = newController()
      val inputs     = Iterator("1", "0", "2")
      val finished   = new CountDownLatch(1)
      val input      = ConsoleInput(
        controller,
        CommandHandler(controller),
        () => finished.countDown(),
        () => inputs.next()
      )

      input.start()
      finished.await(5, TimeUnit.SECONDS) shouldBe true
      input.awaitTermination()
      input.stop()

      controller.getState.lastRoll shouldBe Some((0, (2, 3)))
      inputs.toList shouldBe List("2")

    "finish cleanly when input reaches end of file" in:
      val finished       = new CountDownLatch(1)
      val commandHandler = mock[CommandHandler]
      commandHandler.execute.expects(*).never()
      val input = ConsoleInput(
        mockController(),
        commandHandler,
        () => finished.countDown(),
        () => null
      )

      input.start()
      finished.await(5, TimeUnit.SECONDS) shouldBe true
      input.awaitTermination()
      input.stop()

    "stop cleanly while waiting for input" in:
      val waiting        = new CountDownLatch(1)
      val finished       = new CountDownLatch(1)
      val commandHandler = mock[CommandHandler]
      commandHandler.execute.expects(*).never()
      val input = ConsoleInput(
        mockController(),
        commandHandler,
        () => finished.countDown(),
        () =>
          waiting.countDown()
          new CountDownLatch(1).await()
          null
      )

      input.start()
      waiting.await(5, TimeUnit.SECONDS) shouldBe true
      input.stop()
      finished.await(5, TimeUnit.SECONDS) shouldBe true
      input.awaitTermination()

    "stop on its worker without interrupting itself or reading another command" in:
      val finished            = new CountDownLatch(1)
      val interruptStatus     = ArrayBuffer.empty[Boolean]
      var readCount           = 0
      var input: ConsoleInput = null
      val commandHandler      = mock[CommandHandler]
      commandHandler.execute.expects(Command.Roll).returning(None).once()

      input = ConsoleInput(
        mockController(),
        commandHandler,
        () =>
          interruptStatus += Thread.currentThread().isInterrupted
          finished.countDown()
        ,
        () =>
          readCount += 1
          if readCount == 1 then
            input.stop()
            "1"
          else "0"
      )

      input.start()
      finished.await(5, TimeUnit.SECONDS) shouldBe true
      input.awaitTermination()

      readCount shouldBe 1
      interruptStatus.toVector shouldBe Vector(false)
