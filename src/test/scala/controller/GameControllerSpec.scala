package controller

import configuration.DefaultConfiguration.given
import controller.impl.GameController
import model.board.*
import model.command.*
import model.data.*
import model.dice.*
import model.economy.*
import model.events.*
import model.setup.*
import model.state.*
import model.undo.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import java.util.concurrent.{CountDownLatch, TimeUnit}

class GameControllerSpec extends AnyWordSpec with Matchers:
  given Dice                               = Dice()
  private given eventHandler: EventHandler = EventHandler()

  private def shouldBlockOnControllerMonitor(
      controller: GameController,
      read: () => Any
  ): Unit =
    val started   = new CountDownLatch(1)
    val completed = new CountDownLatch(1)
    val reader    = new Thread(() =>
      started.countDown()
      try read()
      finally completed.countDown()
      ()
    )

    controller.synchronized:
      reader.start()
      started.await()
      val deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(1)
      while reader.getState != Thread.State.BLOCKED &&
        completed.getCount != 0 && System.nanoTime() < deadline
      do Thread.`yield`()
      reader.getState.shouldBe(Thread.State.BLOCKED)

    reader.join()
    completed.getCount shouldBe 0

  "A controller.GameController" should:
    "use the supplied event handler through its convenience factories" in:
      var handlerCalls  = 0
      val customHandler = new EventHandler:
        override def handle(event: Field, state: State): Option[State] =
          handlerCalls += 1
          Some(state)
      val state = State(
        Vector(Player("Alice")),
        board = Board(Vector(StartField(1), ChanceField, FreeParkingField))
      )

      val publicController =
        Controller(state, FixedDice((3, 4)), UndoHistory())(using
          customHandler
        )
      val implementationController =
        GameController(state, FixedDice((3, 4)))(using
          summon[UndoHistory.Factory],
          customHandler
        )

      publicController.rollDice()
      val callsAfterPublicController = handlerCalls
      implementationController.rollDice()

      callsAfterPublicController should be > 0
      handlerCalls should be > callsAfterPublicController

    "create a separate undo history for each controller" in:
      given Dice                                    = FixedDice((2, 3))
      var historiesCreated                          = 0
      given undoHistoryFactory: UndoHistory.Factory = () =>
        historiesCreated += 1
        UndoHistory()
      val state = State(
        Vector(Player("Alice"), Player("Renee"))
      )
      val first  = Controller(state)
      val second = Controller(state)

      historiesCreated shouldBe 2

      first.rollDice()
      first.endTurn()

      first.canUndo shouldBe true
      second.canUndo shouldBe false

      first.undo()
      first.canUndo shouldBe false
      second.canUndo shouldBe false
    "synchronize state and history reads with controller mutations" in:
      val controller = GameController(State(Vector(Player("Alice"))))
      val reads      = Seq(
        () => controller.getState,
        () => controller.canUndo,
        () => controller.canRedo,
        () => controller.getViewState
      )

      reads.foreach(shouldBlockOnControllerMonitor(controller, _))

    "initialize with correct players" in:
      val players    = Vector(Player("Alice"), Player("Renee"))
      val controller = GameController(State(players), FixedDice((3, 4)))

      controller.getState.players shouldBe players

    "normally use a dice provider that returns valid rolls" in:
      val players = Vector(Player("Alice"), Player("Renee"))
      val roll    = GameController(State(players)).dice.roll

      roll._1 should (be >= 1 and be <= 6)
      roll._2 should (be >= 1 and be <= 6)

    "return the board from its current game state" in:
      val initialState = State(
        Vector(Player("A")),
        board = Board(Vector(StartField(1), ChanceField, FreeParkingField))
      )
      val controller = GameController(initialState)

      controller.getState.board shouldBe initialState.board

    "execute a dice roll" in:
      val players    = Vector(Player("Alice"), Player("Renee"))
      val controller = GameController(State(players), FixedDice((3, 4)))

      controller.rollDice()

      controller.getState.players(0).position shouldBe 7

    "manage turn" in:
      val players    = Vector(Player("Alice"), Player("Renee"))
      val controller = GameController(State(players), FixedDice((3, 4)))

      controller.rollDice()
      controller.endTurn()

      val updatedState = controller.getState
      updatedState.currentPlayerIndex shouldBe 1
      updatedState.players(0).position shouldBe 7

    "not undo a dice roll" in:
      val players    = Vector(Player("Alice"), Player("Renee"))
      val controller = GameController(State(players), FixedDice((3, 4)))

      controller.rollDice()

      controller.getState.players(0).position shouldBe 7
      controller.canUndo shouldBe false
      controller.canRedo shouldBe false

    "redo a dice roll" in:
      val players    = Vector(Player("Alice"), Player("Renee"))
      val controller = GameController(State(players), FixedDice((3, 4)))

      controller.rollDice()
      controller.undo()
      controller.redo()

      controller.getState.players(0).position shouldBe 7

    "undo the latest permitted command" in:
      val players    = Vector(Player("Alice"), Player("Renee"))
      val controller = GameController(State(players), FixedDice((3, 4)))

      controller.rollDice()
      controller.endTurn()

      controller.getState.currentPlayerIndex shouldBe 1

      controller.undo()

      controller.getState.currentPlayerIndex shouldBe 0
      controller.getState.players(0).position shouldBe 7

    "manage turn with doubles" in:
      val players    = Vector(Player("Alice"), Player("Renee"))
      val controller = GameController(State(players), FixedDice((3, 3)))

      controller.rollDice()
      controller.endTurn()

      val updatedState = controller.getState

      updatedState.currentPlayerIndex shouldBe 0
      updatedState.players(0).position shouldBe 6

    "manage turn when crossing START" in:
      val players = Vector(
        Player("Alice", position = 40),
        Player("Renee")
      )
      val controller = GameController(State(players), FixedDice((2, 3)))

      controller.rollDice()
      controller.endTurn()

      val updatedState = controller.getState

      updatedState.players(0).position shouldBe
        updatedState.board.relativePosition(40 + 2 + 3)

    "allow buying property" in:
      val players = Vector(
        Player("Alice", position = 3, id = 0),
        Player("Renee", id = 1)
      )
      val controller = GameController(State(players))

      controller.buyProperty() shouldBe ResultStatus.Success

      val state = controller.getState
      state.propertyMap should contain(3 -> 0)

      val price = state.board
        .get(3)
        .asInstanceOf[PropertyField]
        .price

      state.players(0).money shouldBe 1500 - price

      controller.undo()

      val newState = controller.getState
      newState.propertyMap shouldBe Map.empty
      newState.players(0).money shouldBe 1500

    "not change state when buying an invalid property" in:
      val players      = Vector(Player("Alice"), Player("Renee"))
      val initialState = State(players)
      val controller   = GameController(initialState)

      controller.buyProperty() shouldBe ResultStatus.NotPurchasable
      controller.getState shouldBe initialState

    "not allow buying property with insufficient money" in:
      val players = Vector(
        Player("Alice", money = 0, position = 3),
        Player("Renee")
      )
      val initialState = State(players)
      val controller   = GameController(initialState)

      controller.buyProperty() shouldBe ResultStatus.InsufficientFunds
      controller.getState shouldBe initialState

    "not allow buying property already owned by another player" in:
      val players = Vector(
        Player("Alice", position = 3, id = 0),
        Player("Renee", id = 1)
      )
      val initialState = State(players, propertyMap = Map(3 -> 1))
      val controller   = GameController(initialState)

      controller.buyProperty() shouldBe ResultStatus.AlreadyOwned
      controller.getState shouldBe initialState

    "distinguish own property from another player's property" in:
      val players = Vector(
        Player("Alice", position = 3, id = 0),
        Player("Renee", id = 1)
      )

      val ownController = GameController(
        State(players, propertyMap = Map(3 -> 0))
      )

      ownController.buyProperty() shouldBe ResultStatus.OwnerIsYou

      val otherController = GameController(
        State(players, propertyMap = Map(3 -> 1))
      )

      otherController.buyProperty() shouldBe ResultStatus.AlreadyOwned
      otherController.getState.getCurrentFieldOwner shouldBe Some(players(1))

    "allow buying property with exactly enough money" in:
      val position = 3
      val field    = StandardBoard.get(position).asInstanceOf[PropertyField]

      val players = Vector(
        Player("Alice", money = field.price, position = position, id = 0),
        Player("Renee", id = 1)
      )

      val controller = GameController(State(players))

      controller.buyProperty() shouldBe ResultStatus.Success
      controller.getState.players(0).money shouldBe 0
      controller.getState.propertyMap should contain(3 -> 0)

    "not grant an extra turn when lastRoll is missing" in:
      val players = Vector(
        Player("Alice", id = 0),
        Player("Renee", id = 1)
      )

      val setupController = GameController(
        State(players),
        FixedDice((3, 3))
      )
      setupController.rollDice()

      val initialState = State(
        players,
        lastRoll = None,
        turnState = setupController.getState.turnState
      )

      val controller = GameController(initialState, FixedDice((3, 3)))

      controller.endTurn()

      controller.getState.currentPlayerIndex shouldBe 1

    "prevent a bankrupt player from buying property" in:
      val state = State(
        players = Vector(
          Player("Alice", id = 1, position = 5, isBankrupt = true),
          Player("Bob", id = 2),
          Player("Charlie", id = 3)
        )
      )

      val controller = GameController(state)

      controller.buyProperty() shouldBe ResultStatus.PlayerBankrupt
      controller.getState shouldBe state

    "prevent buying property after game over" in:
      val state = State(
        players = Vector(
          Player("Alice", id = 1, position = 5),
          Player("Bob", id = 2, isBankrupt = true)
        ),
        isGameOver = true
      )

      val controller = GameController(state)

      controller.buyProperty() shouldBe ResultStatus.GameOver
      controller.getState shouldBe state
