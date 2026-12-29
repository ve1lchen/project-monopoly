package view.console.selection

import configuration.DefaultConfiguration.given
import controller.setup.{PlayerSetup, SelectedPlayersHandle}
import model.data.Player
import org.scalamock.scalatest.MockFactory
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

class ConsoleSetupSpec extends AnyWordSpec with Matchers with MockFactory:
  private val playerSetup = PlayerSetup()

  private def newSelection(
      onPlayersSelected: Vector[Player] => Unit,
      setup: PlayerSetup = playerSetup
  ): ConsolePlayerSelection =
    new ConsolePlayerSelection(players =>
      onPlayersSelected(SelectedPlayersHandle.toModelPlayers(players))
    )(using
      setup,
      summon[ConsoleSelectionReader]
    )

  private def newSelection(
      onPlayersSelected: Vector[Player] => Unit,
      setup: PlayerSetup,
      readInput: String => String
  ): ConsolePlayerSelection =
    new ConsolePlayerSelection(
      players =>
        onPlayersSelected(SelectedPlayersHandle.toModelPlayers(players)),
      setup,
      readInput
    )

  private def setupThatStopsSelection(
      selection: () => ConsolePlayerSelection
  ): PlayerSetup =
    val setup = mock[PlayerSetup]
    inSequence {
      setup.isValidPlayerCount
        .expects(*)
        .onCall { count =>
          playerSetup.isValidPlayerCount(count)
        }
        .once()
      setup.createPlayers
        .expects(*)
        .onCall { names =>
          val result = playerSetup.createPlayers(names)
          selection().stop()
          result
        }
        .once()
    }
    setup

  private def runSelection(input: String): (Vector[Player], String) =
    val in       = new ByteArrayInputStream(input.getBytes(UTF_8))
    val out      = new ByteArrayOutputStream()
    val selected = new CountDownLatch(1)

    var players   = Vector.empty[Player]
    val selection = newSelection(result =>
      players = result
      selected.countDown()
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
      val inputs          = Iterator("4", "Alice", "Bob", "Charlie", "Diana")
      var prompts         = Vector.empty[String]
      val selected        = mockFunction[Vector[Player], Unit]
      val expectedPlayers = SelectedPlayersHandle.toModelPlayers(
        playerSetup
          .createPlayers(Vector("Alice", "Bob", "Charlie", "Diana"))
          .toOption
          .get
      )
      selected
        .expects(
          expectedPlayers
        )
        .once()
      val selection = newSelection(
        selected,
        playerSetup,
        prompt =>
          prompts :+= prompt
          inputs.next()
      )

      selection.start()
      selection.awaitTermination()

      prompts shouldBe Vector(
        "Enter players count: ",
        "Enter Player 1 name: ",
        "Enter Player 2 name: ",
        "Enter Player 3 name: ",
        "Enter Player 4 name: "
      )

    "use the injected setup service to validate and create players" in:
      val injectedSetup   = mock[PlayerSetup]
      val expectedPlayers = Vector(Player("Alice", 0), Player("Renee", 1))
      inSequence {
        injectedSetup.isValidPlayerCount.expects(2).returning(true).once()
        injectedSetup.createPlayers
          .expects(Vector("Alice", "Renee"))
          .returning(
            Right(SelectedPlayersHandle.fromModelPlayers(expectedPlayers))
          )
          .once()
      }
      val selected = mockFunction[Vector[Player], Unit]
      selected.expects(expectedPlayers).once()
      val inputs    = Iterator("2", "Alice", "Renee")
      val selection = newSelection(
        selected,
        injectedSetup,
        _ => inputs.next()
      )

      selection.start()
      selection.awaitTermination()

    "run selection on a daemon worker with the expected name" in:
      val inputs                            = Iterator("2", "Alice", "Renee")
      var worker: Option[(String, Boolean)] = None
      val selection                         = newSelection(
        _ =>
          worker = Some(
            (Thread.currentThread().getName, Thread.currentThread().isDaemon)
          ),
        playerSetup,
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
      val selection = newSelection(
        players => selected = players,
        playerSetup,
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
      playerSetup.createPlayers(Vector("", "Renee")) shouldBe
        Left("Player names must not be empty.")

    "report invalid names without submitting a selection" in:
      val input    = new ByteArrayInputStream("2\n\nRenee\n".getBytes(UTF_8))
      val output   = new ByteArrayOutputStream()
      val selected = mockFunction[Vector[Player], Unit]
      selected.expects(*).never()
      val selection = newSelection(selected)

      scala.Console.withIn(input) {
        scala.Console.withOut(output) {
          selection.start()
          selection.awaitTermination()
        }
      }

      selection.stop()
      output.toString(UTF_8) should include("Player names must not be empty.")

    "skip the selection callback when stopped after player creation" in:
      val inputs   = Iterator("2", "Alice", "Renee")
      val selected = mockFunction[Vector[Player], Unit]
      selected.expects(*).never()
      var selection: ConsolePlayerSelection = null
      val stoppingSetup = setupThatStopsSelection(() => selection)
      selection = newSelection(
        selected,
        stoppingSetup,
        _ => inputs.next()
      )

      selection.start()
      selection.awaitTermination()

    "avoid reporting invalid names when stopped during player creation" in:
      val inputs   = Iterator("2", "", "Renee")
      val output   = new ByteArrayOutputStream()
      val selected = mockFunction[Vector[Player], Unit]
      selected.expects(*).never()
      var selection: ConsolePlayerSelection = null
      val stoppingSetup = setupThatStopsSelection(() => selection)
      selection = newSelection(
        selected,
        stoppingSetup,
        _ => inputs.next()
      )

      scala.Console.withOut(output) {
        selection.start()
        selection.awaitTermination()
      }

      output.toString(
        UTF_8
      ) should not include "Player names must not be empty."

    "stop before retrying an invalid player count" in:
      val output   = new ByteArrayOutputStream()
      val selected = mockFunction[Vector[Player], Unit]
      selected.expects(*).never()
      var selection: ConsolePlayerSelection = null
      val stoppingOutput                    = new OutputStream:
        override def write(value: Int): Unit =
          output.write(value)
          selection.stop()

        override def write(bytes: Array[Byte], start: Int, length: Int): Unit =
          output.write(bytes, start, length)
          selection.stop()

      selection = newSelection(
        selected,
        playerSetup,
        _ => "invalid"
      )

      scala.Console.withOut(new PrintStream(stoppingOutput, true)) {
        selection.start()
        selection.awaitTermination()
      }

      output.toString(UTF_8) should include("Enter players count from 2 to 4.")

    "not report an invalid count if stopped while reading it" in:
      val output   = new ByteArrayOutputStream()
      val selected = mockFunction[Vector[Player], Unit]
      selected.expects(*).never()
      var selection: ConsolePlayerSelection = null
      selection = newSelection(
        selected,
        playerSetup,
        _ =>
          selection.stop()
          "invalid"
      )

      scala.Console.withOut(output) {
        selection.start()
        selection.awaitTermination()
      }

      output.toString(UTF_8) shouldBe ""

    "not report an invalid count if stopped during validation" in:
      val output   = new ByteArrayOutputStream()
      val selected = mockFunction[Vector[Player], Unit]
      selected.expects(*).never()
      var selection: ConsolePlayerSelection = null
      val stoppingSetup                     = mock[PlayerSetup]
      stoppingSetup.isValidPlayerCount
        .expects(1)
        .onCall { _ =>
          selection.stop()
          false
        }
        .once()
      stoppingSetup.createPlayers.expects(*).never()

      selection = newSelection(
        selected,
        stoppingSetup,
        _ => "1"
      )

      scala.Console.withOut(output) {
        selection.start()
        selection.awaitTermination()
      }

      output.toString(UTF_8) shouldBe ""

    "finish cleanly on end of file while selecting the count or names" in:
      for inputText <- Vector("", "2\nAlice\n") do
        val input    = new ByteArrayInputStream(inputText.getBytes(UTF_8))
        val output   = new ByteArrayOutputStream()
        val selected = mockFunction[Vector[Player], Unit]
        selected.expects(*).never()
        val selection = newSelection(selected)

        scala.Console.withIn(input) {
          scala.Console.withOut(output) {
            selection.start()
            selection.awaitTermination()
          }
        }

        selection.stop()
        output.toString(
          UTF_8
        ) should not include "Enter players count from 2 to 4."

    "finish without selecting players when stopped while waiting for the count" in:
      val input    = new BlockingInputStream("")
      val output   = new ByteArrayOutputStream()
      val selected = mockFunction[Vector[Player], Unit]
      selected.expects(*).never()
      val selection = newSelection(selected)

      scala.Console.withIn(input) {
        scala.Console.withOut(output) {
          selection.start()
          input.waiting.await(5, TimeUnit.SECONDS) shouldBe true
          selection.stop()
          input.release.countDown()
          selection.awaitTermination()
        }
      }

    "finish without selecting players when stopped between player names" in:
      val input    = new BlockingInputStream("2\nAlice\n")
      val output   = new ByteArrayOutputStream()
      val selected = mockFunction[Vector[Player], Unit]
      selected.expects(*).never()
      val selection = newSelection(selected)

      scala.Console.withIn(input) {
        scala.Console.withOut(output) {
          selection.start()
          input.waiting.await(5, TimeUnit.SECONDS) shouldBe true
          selection.stop()
          input.release.countDown()
          selection.awaitTermination()
        }
      }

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
