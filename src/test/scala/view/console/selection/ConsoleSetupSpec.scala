package view.console.selection

import model.data.Player
import model.setup.GameSetup
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import java.io.{
  ByteArrayInputStream,
  ByteArrayOutputStream,
  InputStream,
  OutputStream,
  PrintStream
}
import java.nio.charset.StandardCharsets.UTF_8
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class ConsoleSetupSpec extends AnyWordSpec with Matchers:
  private val gameSetup = GameSetup()

  private def setupThatStopsSelection(
      selection: () => ConsolePlayerSelection
  ): GameSetup =
    new GameSetup:
      override def isValidPLayerCount(count: Int): Boolean =
        gameSetup.isValidPLayerCount(count)

      override def createPlayers(
          names: Vector[String]
      ): Either[String, Vector[Player]] =
        val result = gameSetup.createPlayers(names)
        selection().stop()
        result

  private def runSelection(input: String): (Vector[Player], String) =
    val in       = new ByteArrayInputStream(input.getBytes(UTF_8))
    val out      = new ByteArrayOutputStream()
    val selected = new CountDownLatch(1)

    var players   = Vector.empty[Player]
    val selection = new ConsolePlayerSelection(
      result =>
        players = result
        selected.countDown()
      ,
      gameSetup
    )

    scala.Console.withIn(in) {
      scala.Console.withOut(out) {
        selection.start()
        selected.await(5, TimeUnit.SECONDS) shouldBe true
        selection.awaitTermination()
      }
    }

    selection.stop()
    (players, out.toString(UTF_8))

  "ConsolePlayerSelection" should:
    "read player names" in:
      val (players, output) = runSelection("2\nAlice\nRenee\n")

      players shouldBe Vector(
        Player(name = "Alice", id = 0),
        Player(name = "Renee", id = 1)
      )

      output should include("Enter players count:")
      output should include("Enter Player 1 name:")
      output should include("Enter Player 2 name:")

    "accept the maximum player count and submit the selection once" in:
      val inputs        = Iterator("4", "Alice", "Bob", "Charlie", "Diana")
      var prompts       = Vector.empty[String]
      var selected      = Vector.empty[Player]
      var callbackCount = 0
      val selection     = new ConsolePlayerSelection(
        players =>
          selected = players
          callbackCount += 1
        ,
        gameSetup,
        prompt =>
          prompts :+= prompt
          inputs.next()
      )

      selection.start()
      selection.awaitTermination()

      selected.map(_.name) shouldBe Vector("Alice", "Bob", "Charlie", "Diana")
      callbackCount shouldBe 1
      prompts shouldBe Vector(
        "Enter players count: ",
        "Enter Player 1 name: ",
        "Enter Player 2 name: ",
        "Enter Player 3 name: ",
        "Enter Player 4 name: "
      )

    "use the injected setup service to validate and create players" in:
      var validatedCount = 0
      var createdNames   = Vector.empty[String]
      val injectedSetup  = new GameSetup:
        override def isValidPLayerCount(count: Int): Boolean =
          validatedCount += 1
          count == 2

        override def createPlayers(
            names: Vector[String]
        ): Either[String, Vector[Player]] =
          createdNames = names
          Right(names.zipWithIndex.map { case (name, id) => Player(name, id) })

      var selected  = Vector.empty[Player]
      val inputs    = Iterator("2", "Alice", "Renee")
      val selection = new ConsolePlayerSelection(
        players => selected = players,
        injectedSetup,
        _ => inputs.next()
      )

      selection.start()
      selection.awaitTermination()

      validatedCount shouldBe 1
      createdNames shouldBe Vector("Alice", "Renee")
      selected shouldBe Vector(Player("Alice", 0), Player("Renee", 1))

    "run selection on a daemon worker with the expected name" in:
      val inputs                            = Iterator("2", "Alice", "Renee")
      var worker: Option[(String, Boolean)] = None
      val selection                         = new ConsolePlayerSelection(
        _ =>
          worker = Some(
            (Thread.currentThread().getName, Thread.currentThread().isDaemon)
          ),
        gameSetup,
        _ => inputs.next()
      )

      selection.start()
      selection.awaitTermination()

      worker shouldBe Some(("Monopoly-Player-Selection", true))

    "ask again after non-numeric input" in:
      val inputs    = Iterator("abc", "2", "Alice", "Renee")
      var prompts   = Vector.empty[String]
      var selected  = Vector.empty[Player]
      val output    = new ByteArrayOutputStream()
      val selection = new ConsolePlayerSelection(
        players => selected = players,
        gameSetup,
        prompt =>
          prompts :+= prompt
          inputs.next()
      )

      scala.Console.withOut(output) {
        selection.start()
        selection.awaitTermination()
      }

      selected.map(_.name) shouldBe Vector("Alice", "Renee")
      prompts shouldBe Vector(
        "Enter players count: ",
        "Enter players count: ",
        "Enter Player 1 name: ",
        "Enter Player 2 name: "
      )
      output.toString(UTF_8).linesIterator.toVector shouldBe Vector(
        "Enter players count from 2 to 4."
      )

    "ask again after a number outside the allowed range" in:
      for invalidCount <- Vector(1, 5) do
        val (players, output) =
          runSelection(s"$invalidCount\n2\nAlice\nRenee\n")

        players.map(_.name) shouldBe Vector("Alice", "Renee")
        output should include("Enter players count from 2 to 4.")

    "reject empty names during setup validation" in:
      gameSetup.createPlayers(Vector("", "Renee")) shouldBe
        Left("Player names must not be empty.")

    "report invalid names without submitting a selection" in:
      val input     = new ByteArrayInputStream("2\n\nRenee\n".getBytes(UTF_8))
      val output    = new ByteArrayOutputStream()
      var selected  = false
      val selection =
        new ConsolePlayerSelection(_ => selected = true, gameSetup)

      scala.Console.withIn(input) {
        scala.Console.withOut(output) {
          selection.start()
          selection.awaitTermination()
        }
      }

      selection.stop()
      selected shouldBe false
      output.toString(UTF_8) should include("Player names must not be empty.")

    "skip the selection callback when stopped after player creation" in:
      val inputs                            = Iterator("2", "Alice", "Renee")
      var selected                          = false
      var selection: ConsolePlayerSelection = null
      val stoppingSetup = setupThatStopsSelection(() => selection)
      selection = new ConsolePlayerSelection(
        _ => selected = true,
        stoppingSetup,
        _ => inputs.next()
      )

      selection.start()
      selection.awaitTermination()

      selected shouldBe false

    "avoid reporting invalid names when stopped during player creation" in:
      val inputs                            = Iterator("2", "", "Renee")
      val output                            = new ByteArrayOutputStream()
      var selected                          = false
      var selection: ConsolePlayerSelection = null
      val stoppingSetup = setupThatStopsSelection(() => selection)
      selection = new ConsolePlayerSelection(
        _ => selected = true,
        stoppingSetup,
        _ => inputs.next()
      )

      scala.Console.withOut(output) {
        selection.start()
        selection.awaitTermination()
      }

      selected shouldBe false
      output.toString(
        UTF_8
      ) should not include "Player names must not be empty."

    "stop before retrying an invalid player count" in:
      val output                            = new ByteArrayOutputStream()
      var selected                          = false
      var selection: ConsolePlayerSelection = null
      val stoppingOutput                    = new OutputStream:
        override def write(value: Int): Unit =
          output.write(value)
          selection.stop()

        override def write(bytes: Array[Byte], start: Int, length: Int): Unit =
          output.write(bytes, start, length)
          selection.stop()

      selection = new ConsolePlayerSelection(
        _ => selected = true,
        gameSetup,
        _ => "invalid"
      )

      scala.Console.withOut(new PrintStream(stoppingOutput, true)) {
        selection.start()
        selection.awaitTermination()
      }

      selected shouldBe false
      output.toString(UTF_8) should include("Enter players count from 2 to 4.")

    "not report an invalid count if stopped while reading it" in:
      val output                            = new ByteArrayOutputStream()
      var selected                          = false
      var selection: ConsolePlayerSelection = null
      selection = new ConsolePlayerSelection(
        _ => selected = true,
        gameSetup,
        _ =>
          selection.stop()
          "invalid"
      )

      scala.Console.withOut(output) {
        selection.start()
        selection.awaitTermination()
      }

      selected shouldBe false
      output.toString(UTF_8) shouldBe ""

    "not report an invalid count if stopped during validation" in:
      val output                            = new ByteArrayOutputStream()
      var selected                          = false
      var selection: ConsolePlayerSelection = null
      val stoppingSetup                     = new GameSetup:
        override def isValidPLayerCount(count: Int): Boolean =
          selection.stop()
          false

        override def createPlayers(
            names: Vector[String]
        ): Either[String, Vector[Player]] =
          gameSetup.createPlayers(names)

      selection = new ConsolePlayerSelection(
        _ => selected = true,
        stoppingSetup,
        _ => "1"
      )

      scala.Console.withOut(output) {
        selection.start()
        selection.awaitTermination()
      }

      selected shouldBe false
      output.toString(UTF_8) shouldBe ""

    "finish cleanly on end of file while selecting the count or names" in:
      for inputText <- Vector("", "2\nAlice\n") do
        val input     = new ByteArrayInputStream(inputText.getBytes(UTF_8))
        val output    = new ByteArrayOutputStream()
        var selected  = false
        val selection =
          new ConsolePlayerSelection(_ => selected = true, gameSetup)

        scala.Console.withIn(input) {
          scala.Console.withOut(output) {
            selection.start()
            selection.awaitTermination()
          }
        }

        selection.stop()
        selected shouldBe false
        output.toString(
          UTF_8
        ) should not include "Enter players count from 2 to 4."

    "finish without selecting players when stopped while waiting for the count" in:
      val input     = new BlockingInputStream("")
      val output    = new ByteArrayOutputStream()
      var selected  = false
      val selection =
        new ConsolePlayerSelection(_ => selected = true, gameSetup)

      scala.Console.withIn(input) {
        scala.Console.withOut(output) {
          selection.start()
          input.waiting.await(5, TimeUnit.SECONDS) shouldBe true
          selection.stop()
          input.release.countDown()
          selection.awaitTermination()
        }
      }

      selected shouldBe false

    "finish without selecting players when stopped between player names" in:
      val input     = new BlockingInputStream("2\nAlice\n")
      val output    = new ByteArrayOutputStream()
      var selected  = false
      val selection =
        new ConsolePlayerSelection(_ => selected = true, gameSetup)

      scala.Console.withIn(input) {
        scala.Console.withOut(output) {
          selection.start()
          input.waiting.await(5, TimeUnit.SECONDS) shouldBe true
          selection.stop()
          input.release.countDown()
          selection.awaitTermination()
        }
      }

      selected shouldBe false

  private class BlockingInputStream(prefix: String) extends InputStream:
    private val bytes  = prefix.getBytes(UTF_8)
    private var offset = 0
    val waiting        = new CountDownLatch(1)
    val release        = new CountDownLatch(1)

    override def read(): Int =
      if offset < bytes.length then
        val value = bytes(offset) & 0xff
        offset += 1
        value
      else
        waiting.countDown()
        release.await(5, TimeUnit.SECONDS)
        -1

    override def read(target: Array[Byte], start: Int, length: Int): Int =
      if length == 0 then 0
      else if offset < bytes.length then
        val count = math.min(length, bytes.length - offset)
        Array.copy(bytes, offset, target, start, count)
        offset += count
        count
      else
        waiting.countDown()
        release.await(5, TimeUnit.SECONDS)
        -1
