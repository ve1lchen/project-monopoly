package view.application

import configuration.DefaultConfiguration.given
import controller.Controller
import controller.setup.SelectedPlayersHandle
import model.board.{Board, ChestField, StandardBoard, StartField}
import model.data.Player
import model.dice.{Dice, FixedDice}
import model.economy.DevelopmentLevel
import model.events.EventHandler
import model.state.State
import model.turn.TurnState
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.application.impl.GameLauncher

class GameLauncherSpec extends AnyWordSpec with Matchers:

  "GameLauncher" should:
    "launch through the standard factories by default" in:
      given Dice.Factory = () => FixedDice((1, 1))

      val players = Vector(Player("Alice", id = 0), Player("Bob", id = 1))
      val session =
        new GameLauncher().launch(
          SelectedPlayersHandle.fromModelPlayers(players)
        )

      session.controller.getState.players shouldBe players
      session.controller.getState.board.fields shouldBe StandardBoard.fields

    "use an overridden board layout independently from board construction" in:
      given Dice.Factory = () => FixedDice((1, 1))
      val layout         = Vector(StartField(10), StartField(20), ChestField)
      given Board.Layout = layout

      val players = Vector(Player("Alice", id = 0), Player("Bob", id = 1))
      val session =
        new GameLauncher().launch(
          SelectedPlayersHandle.fromModelPlayers(players)
        )

      session.controller.getState.board.fields shouldBe layout

    "use locally overridden component factories during launch" in:
      var boardFactoryCalls      = 0
      var stateFactoryCalls      = 0
      var controllerFactoryCalls = 0

      given Dice.Factory                      = () => FixedDice((1, 1))
      given customBoardFactory: Board.Factory = fields =>
        boardFactoryCalls += 1
        Board(fields)
      given customStateFactory: State.Factory = (
          players: Vector[Player],
          currentPlayerIndex: Int,
          isGameOver: Boolean,
          propertyMap: Map[Int, Int],
          levels: Map[Int, DevelopmentLevel],
          board: Board,
          lastRoll: Option[(Int, (Int, Int))],
          turnState: TurnState
      ) =>
        stateFactoryCalls += 1
        State(
          players,
          currentPlayerIndex,
          isGameOver,
          propertyMap,
          levels,
          board,
          lastRoll,
          turnState
        )
      given customControllerFactory: Controller.Factory =
        (state, dice, undoHistory, eventHandler) =>
          controllerFactoryCalls += 1
          Controller(state, dice, undoHistory, eventHandler)

      val players = Vector(Player("Alice", id = 0), Player("Bob", id = 1))
      val session =
        new GameLauncher().launch(
          SelectedPlayersHandle.fromModelPlayers(players)
        )

      boardFactoryCalls shouldBe 1
      stateFactoryCalls shouldBe 1
      controllerFactoryCalls shouldBe 1
      session.controller.getState.players shouldBe players
      session.controller.getState.board.fields shouldBe StandardBoard.fields

    "use the configured event-handler factory when processing a roll" in:
      var eventHandlerFactoryCalls           = 0
      var eventHandlerCalls                  = 0
      given Dice.Factory                     = () => FixedDice((1, 1))
      given eventBoardFactory: Board.Factory =
        _ => Board(Vector(StartField(1), StartField(2), ChestField))
      given customEventHandlerFactory: EventHandler.Factory = () =>
        eventHandlerFactoryCalls += 1
        (event: model.board.Field, state: State) =>
          eventHandlerCalls += 1
          Some(state)

      val players = Vector(Player("Alice", id = 0), Player("Bob", id = 1))
      val session =
        new GameLauncher().launch(
          SelectedPlayersHandle.fromModelPlayers(players)
        )

      eventHandlerFactoryCalls shouldBe 1
      session.controller.rollDice()

      eventHandlerFactoryCalls shouldBe 1
      eventHandlerCalls should be > 0

    "create a separate Dice for each game launch" in:
      var diceFactoryCalls = 0
      given Dice.Factory   = () =>
        diceFactoryCalls += 1
        FixedDice((diceFactoryCalls, diceFactoryCalls))

      val players  = Vector(Player("Alice", id = 0), Player("Bob", id = 1))
      val launcher = new GameLauncher()
      val selected = SelectedPlayersHandle.fromModelPlayers(players)
      val first    = launcher.launch(selected)
      val second   = launcher.launch(selected)

      diceFactoryCalls shouldBe 2
      first.controller.dice should not be theSameInstanceAs(
        second.controller.dice
      )
      first.controller.dice.roll shouldBe (1, 1)
      second.controller.dice.roll shouldBe (2, 2)
