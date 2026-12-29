package view.console.gameplay

import configuration.DefaultConfiguration.given
import controller.Controller
import model.board.*
import model.command.*
import model.data.*
import model.dice.*
import model.economy.*
import model.events.*
import model.state.*
import model.state.impl.GameState
import model.undo.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

import java.io.{ByteArrayInputStream, ByteArrayOutputStream, PrintStream}
import java.nio.charset.StandardCharsets.UTF_8

class ConsoleUISpec extends AnyWordSpec with Matchers:
  private given eventHandler: EventHandler = EventHandler()

  private def newState(): GameState =
    GameState(Vector(Player("Alice", id = 0), Player("Renee", id = 1)))

  /** Feeds the given lines to the UI as stdin and returns the controller (to
    * check the resulting game state) and the printed text. The text is
    * normalized: ANSI escape codes are removed, whitespace is collapsed and
    * everything is lower-cased. So spaces, line breaks, colors and letter case
    * in the layout do not matter. The input must end with "0" or EOF so the UI
    * input component can stop.
    * @param input
    *   the commands
    * @param state
    *   the state
    * @param dice
    *   the dice
    * @return
    */
  private def runUi(
      input: String,
      state: GameState = newState(),
      dice: (Int, Int) = (2, 3)
  ): (Controller, String) =
    val controller = Controller(state, new FixedDice(dice))
    val ui         = ConsoleUI(controller)
    val in         = new ByteArrayInputStream(input.getBytes(UTF_8))
    val out        = new ByteArrayOutputStream()
    val printer    = new PrintStream(out, true, UTF_8)

    scala.Console.withIn(in):
      scala.Console.withOut(printer):
        ui.start()
        ui.awaitInputTermination()

    (controller, normalize(out.toString(UTF_8)))

  private def normalize(raw: String): String =
    raw
      .replaceAll("\u001b\\[[0-9;]*[A-Za-z]", "")
      .replaceAll("\\s+", " ")
      .trim
      .toLowerCase

  "ConsoleUI" should:

    "use a locally supplied contextual input reader" in:
      var reads = 0
      given ConsoleInputReader with
        override def read(): String =
          reads += 1
          "0"

      val ui      = ConsoleUI(Controller(newState(), new FixedDice((2, 3))))
      val output  = new ByteArrayOutputStream()
      val printer = new PrintStream(output, true, UTF_8)

      scala.Console.withOut(printer):
        ui.start()
        ui.awaitInputTermination()

      reads shouldBe 1
      output.toString(UTF_8) should include("MONOPOLY")

    "display the ui" in:
      val (_, text) = runUi("0\n")

      text should include("monopoly")
      text should include(">>")

    "show the reason when a property purchase is rejected" in:
      val (_, text) = runUi("2\n0\n")

      text should include("this space cannot be purchased")

    "clear the screen before displaying the ui" in:
      val controller = Controller(newState(), new FixedDice((2, 3)))
      val ui         = ConsoleUI(controller)
      val input      = new ByteArrayInputStream("0\n".getBytes(UTF_8))
      val output     = new ByteArrayOutputStream()
      val printer    = new PrintStream(output, true, UTF_8)

      scala.Console.withIn(input) {
        scala.Console.withOut(printer) {
          ui.start()
          ui.awaitInputTermination()
        }
      }

      output.toString(UTF_8) should include("\u001b[H\u001b[2J\u001b[3J")

    "show results when the game is over" in:
      val controller = Controller(
        GameState(Vector(Player("Alice"), Player("Renee")))
          .copy(isGameOver = true),
        new FixedDice((2, 3))
      )
      val ui      = ConsoleUI(controller)
      val input   = new ByteArrayInputStream("0\n".getBytes(UTF_8))
      val output  = new ByteArrayOutputStream()
      val printer = new PrintStream(output, true, UTF_8)

      scala.Console.withIn(input):
        scala.Console.withOut(printer):
          ui.start()
          ui.awaitInputTermination()

      val text = output.toString(UTF_8)
      text should include("RESULTS")
      text should include("Alice")
      text should include("Renee")

    "not show results when the user exits before the game is over" in:
      val (_, text) = runUi("0\n")
      text should include("alice")
      text should not include "results"

    "show the current player and his money on the first screen" in:
      val (controller, text) = runUi("0\n")
      text should include("alice")
      text should include("1500")
      controller.getState shouldBe newState()

    "not change the game state when the user exits immediately" in:
      val (controller, _) = runUi("0\n")
      controller.getState.currentPlayerIndex shouldBe 0
      controller.getState.canRoll shouldBe true
      controller.getState.lastRoll shouldBe None

    "omit property details when the current field is not a property" in:
      val (_, text) = runUi("0\n")

      text should include("current field: start")
      text should not include "cost:"
      text should not include "field has no owner"
      text should not include "owner:"

    "roll the dice and move the current player" in:
      val (controller, text) = runUi("1\n0\n")
      val state              = controller.getState
      state.getCurrentPlayer.position shouldBe 5
      state.lastRoll shouldBe Some((0, (2, 3)))
      state.canEnd shouldBe true
      text should include(StandardBoard.get(5).name.toLowerCase)

    "ignore a second roll in the same turn" in:
      val (controller, _) = runUi("1\n1\n0\n")
      controller.getState.getCurrentPlayer.position shouldBe 5

    val remainingMoney =
      1500 - StandardBoard.get(5).asInstanceOf[PropertyField].price

    "buy the current property" in:
      val (controller, text) = runUi("1\n2\n0\n")
      val state              = controller.getState
      state.propertyMap shouldBe Map(5 -> 0)
      state.players(0).money shouldBe remainingMoney
      text should include(remainingMoney.toString)

    "not charge the player when buying on a non-purchasable field" in:
      val (controller, _) = runUi("2\n0\n")
      controller.getState.propertyMap shouldBe empty
      controller.getState.players(0).money shouldBe 1500

    "not charge the player twice for the same property" in:
      val (controller, _) = runUi("1\n2\n2\n0\n")
      controller.getState.players(0).money shouldBe remainingMoney
      controller.getState.propertyMap shouldBe Map(5 -> 0)

    "not let another player buy an owned property" in:
      val (controller, _) = runUi("1\n2\n3\n1\n2\n0\n")
      val state           = controller.getState
      state.currentPlayerIndex shouldBe 1
      state.players(1).money shouldBe 1475
      state.propertyMap shouldBe Map(5 -> 0)

    "switch to the next player after a roll and end of turn" in:
      val (controller, _) = runUi("1\n3\n0\n")
      controller.getState.currentPlayerIndex shouldBe 1
      controller.getState.canRoll shouldBe true

    "undo end of turn" in:
      val (controller, _) = runUi("1\n3\n4\n0\n")
      controller.getState.currentPlayerIndex shouldBe 0
      controller.getState.canEnd shouldBe true

    "remember who rolled after the turn ends" in:
      val (controller, text) = runUi("1\n3\n0\n")
      controller.getState.lastRoll shouldBe Some((0, (2, 3)))
      text should include("last roll: alice")

    "keep the same player after a double" in:
      val (controller, _) = runUi("1\n3\n0\n", dice = (3, 3))
      controller.getState.currentPlayerIndex shouldBe 0
      controller.getState.canRoll shouldBe true

    "ignore end of turn before the dice were rolled" in:
      val (controller, _) = runUi("3\n0\n")
      controller.getState.currentPlayerIndex shouldBe 0
      controller.getState.canRoll shouldBe true

    "ignore unknown input and keep running" in:
      val (controller, text) = runUi("abc\n9\n\n0\n")
      controller.getState shouldBe newState()
      text should include("alice")
      text.sliding(2).count(_ == ">>") shouldBe 4

    "display the money of every player" in:
      val (_, text) = runUi("1\n2\n3\n0\n")
      text should include(remainingMoney.toString)
      text should include("1500")

    "show input invitation" in:
      val (_, text) = runUi("0\n")
      text should include(">>")

    "show - if no one rolled yet" in:
      val (_, text) = runUi("0\n")
      text should include("last roll: -")

    "show properties in result screen" in:
      val state = newState().copy(
        propertyMap = Map(5 -> 0, 15 -> 0),
        isGameOver = true
      )
      val (_, text) = runUi("0\n", state)
      text should include("alice || 1500 || properties: 5, 15")
      text should include("renee || 1500 || properties: ")

    "show field owner" in:
      val (_, text) = runUi("1\n2\n0\n")
      text should include("owner:")

    "show the unowned property's price and ownership status" in:
      val state = newState().copy(
        players = Vector(
          Player("Alice", position = 1, id = 0),
          Player("Renee", id = 1)
        )
      )

      val (_, text) = runUi("0\n", state)

      text should include("cost: 60")
      text should include("field has no owner")
      text should not include "owner:"

    "show only the commands available in each turn state" in:
      val (_, initialText) = runUi("0\n")
      initialText should include("[1] roll")
      initialText should not include "[2] buy"
      initialText should not include "[3] end turn"
      initialText should not include "[4] undo"
      initialText should not include "[5] redo"
      initialText should not include "some("
      initialText should not include "none"

      val (_, actionText) = runUi("1\n0\n")
      actionText should include("[2] buy")
      actionText should include("[3] end turn")
      actionText should not include "[4] undo"
      actionText should not include "[5] redo"
      actionText should not include "some("
      actionText should not include "none"

      val (_, historyText) = runUi("1\n3\n4\n5\n0\n")
      historyText should include("[4] undo")
      historyText should include("[5] redo")

    "automatically exit when a player goes bankrupt" in:
      val state = newState().copy(
        players = Vector(
          Player("Alice", money = 10, id = 0),
          Player("Renee", id = 1)
        ),
        propertyMap = Map(5 -> 1)
      )

      val (controller, text) = runUi("1\n0\n", state)

      val result = controller.getState

      result.isGameOver shouldBe true
      result.players(0).isBankrupt shouldBe true
      result.players(0).money shouldBe 0
      result.players(1).money shouldBe 1510

      text should include("results")
      text.sliding(2).count(_ == ">>") shouldBe 1

    "immediately exit if the game is already over" in:
      val state = newState().copy(isGameOver = true)

      val (controller, text) = runUi("0\n", state)

      controller.getState shouldBe state
      text should include("results")
      text should not include ">>"

    "continue the game after bankruptcy if two active players remain" in:
      val state = newState().copy(
        players = Vector(
          Player("Alice", money = 10, id = 0),
          Player("Renee", id = 1),
          Player("Charlie", id = 2)
        ),
        propertyMap = Map(5 -> 1)
      )

      val (controller, text) = runUi("1\n3\n0\n", state)

      val result = controller.getState

      result.isGameOver shouldBe false
      result.players(0).isBankrupt shouldBe true
      result.currentPlayerIndex shouldBe 1
      result.canRoll shouldBe true

      text.sliding(2).count(_ == ">>") shouldBe 3

    "redo end of turn" in:
      val (controller, _) = runUi("1\n3\n4\n5\n0\n")
      val state           = controller.getState

      state.currentPlayerIndex shouldBe 1
      state.canRoll shouldBe true
      state.lastRoll shouldBe Some((0, (2, 3)))
      state.getCurrentPlayer.name shouldBe "Renee"
