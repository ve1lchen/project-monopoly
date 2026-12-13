package view.console

import model.{GameSetup, Player}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import java.io.{ByteArrayInputStream, ByteArrayOutputStream}
import java.nio.charset.StandardCharsets.UTF_8
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class ConsoleSetupSpec extends AnyWordSpec with Matchers:
  private def runSelection(input: String): (Vector[Player], String) =
    val in  = new ByteArrayInputStream(input.getBytes(UTF_8))
    val out = new ByteArrayOutputStream()
    val selected = new CountDownLatch(1)

    var players = Vector.empty[Player]
    val selection = new ConsolePlayerSelection(
      result =>
        players = result
        selected.countDown()
    )

    scala.Console.withIn(in) {
      scala.Console.withOut(out) {
        selection.start()
        selected.await(5, TimeUnit.SECONDS) shouldBe true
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

    "ask again after non-numeric input" in:
      val (players, output) = runSelection("abc\n2\nAlice\nRenee\n")

      players.map(_.name) shouldBe Vector("Alice", "Renee")
      output should include("Enter players count from 2 to 4.")

    "ask again after a number outside the allowed range" in:
      for invalidCount <- Vector(1, 5) do
        val (players, output) =
          runSelection(s"$invalidCount\n2\nAlice\nRenee\n")

        players.map(_.name) shouldBe Vector("Alice", "Renee")
        output should include("Enter players count from 2 to 4.")

    "reject empty names during setup validation" in:
      GameSetup.createPlayers(Vector("", "Renee")) shouldBe
        Left("Player names must not be empty.")
