package view

import controller.{Controller, GameController}
import model.{GameState, Player}
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.application.{GameApplication, GameSession, PlayerSelectionSession}

import scala.collection.mutable.ArrayBuffer

class GameApplicationSpec extends AnyWordSpec with Matchers:

  private class RecordingSelection(
                                   name: String,
                                   events: ArrayBuffer[String]
                                 ) extends ManagedLifecycle, PlayerSelection:

    override protected def doStart(): Unit =
      events += s"$name.start"

    override protected def doStop(): Unit =
      events += s"$name.stop"

  private class RecordingGameUI(
                                 name: String,
                                 events: ArrayBuffer[String]
                               ) extends ManagedLifecycle, GameUI:

    override protected def doStart(): Unit =
      events += s"$name.start"

    override protected def doStop(): Unit =
      events += s"$name.stop"

  private val players =
    Vector(Player("Alice", id = 0), Player("Renee", id = 1))

  "GameApplication" should:
    "start multiple role roots after completing player selection" in:
      val events = ArrayBuffer.empty[String]
      val selectionRoots = Vector(
        RecordingSelection("gui-selection", events),
        RecordingSelection("console-selection", events)
      )
      val gameRoots = Vector(
        RecordingGameUI("console-game", events),
        RecordingGameUI("swing-game", events)
      )
      var submitPlayers: Vector[Player] => Unit = _ => ()
      var suppliedController: Option[Controller] = None

      val application = new GameApplication(
        selectionUIFactories = (submit, _onExit) =>
          submitPlayers = submit
          selectionRoots,
        gameUIs = controller =>
          suppliedController = Some(controller)
          gameRoots
      )

      application.start()
      events.toVector shouldBe Vector(
        "gui-selection.start",
        "console-selection.start"
      )

      submitPlayers(players)

      events.toVector shouldBe Vector(
        "gui-selection.start",
        "console-selection.start",
        "gui-selection.stop",
        "console-selection.stop",
        "console-game.start",
        "swing-game.start"
      )
      suppliedController.map(_.getState.players) shouldBe Some(players)

      submitPlayers(players)
      events.count(_.endsWith(".start")) shouldBe 4

  "GameSession" should:
    "stop each attached game UI when the session stops" in:
      val events = ArrayBuffer.empty[String]
      val session = new GameSession(GameController(GameState(players)))
      session.attach(RecordingGameUI("console-game", events))
      session.attach(RecordingGameUI("swing-game", events))
      session.isStopped shouldBe false

      session.start()
      session.stop()
      session.isStopped shouldBe true

      events.toVector shouldBe Vector(
        "console-game.start",
        "swing-game.start",
        "console-game.stop",
        "swing-game.stop"
      )

  "PlayerSelectionSession" should:
    "stop selection roots once and ignore submissions after completion or cancellation" in:
      val events = ArrayBuffer.empty[String]
      var selected = Vector.empty[Player]
      val completed = new PlayerSelectionSession(players => selected = players)
      val selectionUI = RecordingSelection("selection", events)

      completed.attach(selectionUI)
      completed.isCompleted shouldBe false
      completed.isStopped shouldBe false
      completed.start()
      completed.submit(players)
      completed.submit(Vector.empty)
      completed.stop()

      selected shouldBe players
      completed.isCompleted shouldBe true
      completed.isStopped shouldBe false
      completed.isTerminal shouldBe true
      events.toVector shouldBe Vector("selection.start", "selection.stop")

      val cancelledEvents = ArrayBuffer.empty[String]
      val cancelled = new PlayerSelectionSession(_ => fail("cancelled session must not submit"))
      cancelled.attach(RecordingSelection("cancelled", cancelledEvents))
      cancelled.start()
      cancelled.stop()
      cancelled.submit(players)

      cancelled.isStopped shouldBe true
      cancelled.isCompleted shouldBe false
      cancelledEvents.toVector shouldBe Vector("cancelled.start", "cancelled.stop")

  "GameApplication" should:
    "stop the selection session when a selection UI exits" in:
      val events = ArrayBuffer.empty[String]
      var submitPlayers: Vector[Player] => Unit = _ => ()
      var exitSelection: () => Unit = () => ()
      var gameFactoryCalls = 0

      val application = new GameApplication(
        selectionUIFactories = (submit, onExit) =>
          submitPlayers = submit
          exitSelection = onExit
          Vector(RecordingSelection("selection", events)),
        gameUIs = _ =>
          gameFactoryCalls += 1
          Vector.empty
      )

      application.start()
      exitSelection()
      submitPlayers(players)

      events.toVector shouldBe Vector("selection.start", "selection.stop")
      gameFactoryCalls shouldBe 0