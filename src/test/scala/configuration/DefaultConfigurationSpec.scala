package configuration

import configuration.DefaultConfiguration.given
import controller.Controller
import controller.setup.{PlayerSetup, SelectedPlayersHandle}
import model.board.{Board, StandardBoard}
import model.data.Player
import model.dice.{Dice, FixedDice}
import model.events.EventHandler
import model.state.State
import model.undo.UndoHistory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.application.Application

class DefaultConfigurationSpec extends AnyWordSpec with Matchers:

  "DefaultConfiguration" should:
    "allow the application companion factory to create a configured application" in:
      Application.apply() shouldBe a[Application]

    "create the application through its configured factory" in:
      val application = applicationFactory()

      application shouldBe a[Application]

    "allow a local application factory to replace the configured one" in:
      val replacement = new Application:
        override def start(): Unit = ()
      given Application.Factory = () => replacement

      summon[Application.Factory]() shouldBe replacement

    "use the existing component companion factories by default" in:
      val board = boardFactory(StandardBoard.fields)
      board.fields shouldBe StandardBoard.fields
      summon[Board.Layout] shouldBe StandardBoard.fields

      PlayerSetup()
        .createPlayers(Vector("Charlie", "Diana"))
        .map(SelectedPlayersHandle.toModelPlayers) shouldBe Right(
        Vector(Player("Charlie", id = 0), Player("Diana", id = 1))
      )

    "allow a local player factory to replace the standard factory" in:
      var playersCreated   = 0
      given Player.Factory =
        (name, money, position, inJail, onVacation, isBankrupt, id) =>
          playersCreated += 1
          Player(name, money, position, inJail, onVacation, isBankrupt, id)

      PlayerSetup()
        .createPlayers(Vector("Charlie", "Diana"))
        .map(SelectedPlayersHandle.toModelPlayers) shouldBe Right(
        Vector(Player("Charlie", id = 0), Player("Diana", id = 1))
      )
      playersCreated shouldBe 2

    "create a fresh undo history for each controller" in:
      var historiesCreated      = 0
      given Dice                = FixedDice((1, 1))
      given UndoHistory.Factory = () =>
        historiesCreated += 1
        UndoHistory()

      val state = State(
        Vector(Player("Alice", id = 0), Player("Bob", id = 1))
      )
      val createController = controllerFactory
      val first            = createController(
        state,
        summon[Dice],
        summon[UndoHistory.Factory](),
        summon[EventHandler.Factory]()
      )
      val second = createController(
        state,
        summon[Dice],
        summon[UndoHistory.Factory](),
        summon[EventHandler.Factory]()
      )

      historiesCreated shouldBe 2

      first.rollDice()
      first.endTurn()

      first.canUndo shouldBe true
      second.canUndo shouldBe false
