package view.application

import configuration.DefaultConfiguration.given
import view.application.impl.*

import controller.Controller
import controller.setup.SelectedPlayersHandle
import model.board.{Board, ChestField, StartField}
import model.data.Player
import model.dice.{Dice, FixedDice}
import model.events.EventHandler
import model.state.State
import org.scalamock.scalatest.MockFactory
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.{GameUI, PlayerSelection}

class GameApplicationSpec extends AnyWordSpec with Matchers with MockFactory:
  given Dice                               = Dice()
  private given eventHandler: EventHandler = EventHandler()

  private val players =
    Vector(Player("Alice", id = 0), Player("Renee", id = 1))
  private val selectedPlayers = SelectedPlayersHandle.fromModelPlayers(players)

  "GameApplication" should:
    "use the configured event-handler factory for gameplay rolls" in:
      var eventHandlerFactoryCalls                     = 0
      var eventHandlerCalls                            = 0
      var submitPlayers: SelectedPlayersHandle => Unit = _ => ()
      var launchedController: Option[Controller]       = None
      given Dice.Factory                               = () => FixedDice((1, 1))
      given eventBoardFactory: Board.Factory           =
        _ => Board(Vector(StartField(1), StartField(2), ChestField))
      given customEventHandlerFactory: EventHandler.Factory = () =>
        eventHandlerFactoryCalls += 1
        (event: model.board.Field, state: State) =>
          eventHandlerCalls += 1
          Some(state)

      val application = Application(
        selectionUIFactories = (submit, _onExit) =>
          submitPlayers = submit
          Vector.empty
        ,
        gameUIs = controller =>
          launchedController = Some(controller)
          Vector.empty
      )

      application.start()
      submitPlayers(selectedPlayers)
      eventHandlerFactoryCalls shouldBe 1
      launchedController.get.rollDice()

      eventHandlerFactoryCalls shouldBe 1
      eventHandlerCalls should be > 0

    "start multiple role roots after completing player selection" in:
      val selectionRoots = Vector(mock[PlayerSelection], mock[PlayerSelection])
      val gameRoots      = Vector(mock[GameUI], mock[GameUI])
      var submitPlayers: SelectedPlayersHandle => Unit = _ => ()
      var suppliedController: Option[Controller]       = None
      given Dice.Factory                               = () => FixedDice((2, 3))

      inSequence {
        (() => selectionRoots(0).start()).expects().once()
        (() => selectionRoots(1).start()).expects().once()
        (() => selectionRoots(0).stop()).expects().once()
        (() => selectionRoots(1).stop()).expects().once()
        (() => gameRoots(0).start()).expects().once()
        (() => gameRoots(1).start()).expects().once()
      }

      val application = new GameApplication(
        selectionUIFactories = (submit, _onExit) =>
          submitPlayers = submit
          selectionRoots
        ,
        gameUIs = controller =>
          suppliedController = Some(controller)
          gameRoots
      )

      application.start()

      submitPlayers(selectedPlayers)

      suppliedController.map(_.getState.players) shouldBe Some(players)
      suppliedController.map(_.dice.roll) shouldBe Some((2, 3))

      submitPlayers(selectedPlayers)

  "GameSession" should:
    "stop each attached game UI when the session stops" in:
      val session     = new GameSession(Controller(State(players)))
      val consoleGame = mock[GameUI]
      val swingGame   = mock[GameUI]
      inSequence {
        (() => consoleGame.start()).expects().once()
        (() => swingGame.start()).expects().once()
        (() => consoleGame.stop()).expects().once()
        (() => swingGame.stop()).expects().once()
      }
      session.attach(consoleGame)
      session.attach(swingGame)
      session.isStopped shouldBe false

      session.start()
      session.stop()
      session.isStopped shouldBe true

  "PlayerSelectionSession" should:
    "stop selection roots once and ignore submissions after completion or cancellation" in:
      val selected    = mockFunction[SelectedPlayersHandle, Unit]
      val completed   = new PlayerSelectionSession(selected)
      val selectionUI = mock[PlayerSelection]
      selected.expects(selectedPlayers).once()
      inSequence {
        (() => selectionUI.start()).expects().once()
        (() => selectionUI.stop()).expects().once()
      }

      completed.attach(selectionUI)
      completed.isCompleted shouldBe false
      completed.isStopped shouldBe false
      completed.start()
      completed.submit(selectedPlayers)
      completed.submit(SelectedPlayersHandle.fromModelPlayers(Vector.empty))
      completed.stop()

      completed.isCompleted shouldBe true
      completed.isStopped shouldBe false
      completed.isTerminal shouldBe true

      val cancelledCallback = mockFunction[SelectedPlayersHandle, Unit]
      cancelledCallback.expects(*).never()
      val cancelledUI = mock[PlayerSelection]
      inSequence {
        (() => cancelledUI.start()).expects().once()
        (() => cancelledUI.stop()).expects().once()
      }
      val cancelled = new PlayerSelectionSession(cancelledCallback)
      cancelled.attach(cancelledUI)
      cancelled.start()
      cancelled.stop()
      cancelled.submit(selectedPlayers)

      cancelled.isStopped shouldBe true
      cancelled.isCompleted shouldBe false

  "GameApplication" should:
    "stop the selection session when a selection UI exits" in:
      val selection                                    = mock[PlayerSelection]
      var submitPlayers: SelectedPlayersHandle => Unit = _ => ()
      var exitSelection: () => Unit                    = () => ()
      val gameUIs = mockFunction[Controller, Vector[GameUI]]
      gameUIs.expects(*).never()
      inSequence {
        (() => selection.start()).expects().once()
        (() => selection.stop()).expects().once()
      }

      val application = new GameApplication(
        selectionUIFactories = (submit, onExit) =>
          submitPlayers = submit
          exitSelection = onExit
          Vector(selection)
        ,
        gameUIs = gameUIs
      )

      application.start()
      exitSelection()
      submitPlayers(selectedPlayers)
