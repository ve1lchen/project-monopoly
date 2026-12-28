package model.events

import model.board.*
import model.command.*
import model.data.*
import model.dice.*
import model.economy.*
import model.events.*
import model.setup.*
import model.state.*
import model.state.impl.GameState
import model.turn.*
import model.undo.*
import model.events.impl.MoneyHandler
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class MoneyEventSpec extends AnyWordSpec with Matchers:
  private given eventHandler: EventHandler = EventHandler()

  private def initialState(position: Int = 0): GameState =
    GameState(
      players = Vector(
        Player("Alice", position = position, id = 1),
        Player("Bob", id = 2)
      )
    )

  private def moneyField(amount: Option[Int]): MoneyField =
    (_: RentContext, _: RentFunctions) => amount

  private def rentField(amount: Option[Int]): RentField[Any] =
    new RentField[Any]:
      override val rentStrategy: RentStrategy =
        (_: RentContext, _: RentFunctions) => amount

  "Money events" should:

    "create default rent functions from the current state" in:
      val state = initialState().copy(
        levels = Map(0 -> DevelopmentLevel.Hotel),
        lastRoll = Some((1, (3, 4)))
      )
      val rentFunctions = RentFunctions.apply(state)

      rentFunctions.developmentLevel shouldBe DevelopmentLevel.Hotel
      rentFunctions.diceRoll shouldBe 7

      val defaults = RentFunctions.apply(initialState())
      defaults.developmentLevel shouldBe DevelopmentLevel.Undeveloped
      defaults.diceRoll shouldBe 0

    "not reward a player for leaving Start" in:
      val result = initialState().movePlayer((2, 3))

      result.players(0).money shouldBe 1500

    "reward a player for passing Start" in:
      val result = initialState(38).movePlayer((2, 3))

      result.players(0).position shouldBe 3
      result.players(0).money shouldBe 1700

    "reward a player exactly once for landing on Start" in:
      val result = initialState(38).movePlayer((1, 1))

      result.players(0).position shouldBe 0
      result.players(0).money shouldBe 1700

    "charge income tax when landing on its field" in:
      val result = initialState().movePlayer((2, 2))

      result.players(0).money shouldBe 1300
      result.players(1).money shouldBe 1500

    "charge luxury tax when landing on its field" in:
      val result = initialState(35).movePlayer((1, 2))

      result.players(0).money shouldBe 1400
      result.players(1).money shouldBe 1500

    "not charge tax when passing its field" in:
      val result = initialState().movePlayer((2, 3))

      result.players(0).money shouldBe 1500

    "process both Start reward and rent during one move" in:
      val state = initialState(38).copy(
        propertyMap = Map(3 -> 2),
        levels = Map(3 -> DevelopmentLevel.Hotel)
      )

      val result = state.movePlayer((2, 3))

      result.players(0).position shouldBe 3
      result.players(0).money shouldBe 1250
      result.players(1).money shouldBe 1950

    "not charge rent when the current player owns the field" in:
      val state = initialState(3).copy(
        propertyMap = Map(3 -> 1),
        levels = Map(3 -> DevelopmentLevel.Hotel)
      )

      val result = state.movePlayer((0, 0))

      result.players(0).money shouldBe 1500
      result.players(1).money shouldBe 1500

    "not charge rent when the field is unowned" in:
      val state = initialState().copy(
        propertyMap = Map.empty
      )

      val result = state.movePlayer((1, 2))

      result.players(0).money shouldBe 1500
      result.players(1).money shouldBe 1500

    "not change money when rent calculates to zero" in:
      val state = initialState().copy(
        propertyMap = Map(0 -> 2)
      )

      val result = MoneyHandler().handle(
        rentField(Some(0)),
        state
      )

      result.get.players(0).money shouldBe 1500
      result.get.players(1).money shouldBe 1500

    "not change money when rent calculates to None" in:
      val state = initialState().copy(
        propertyMap = Map(0 -> 2)
      )

      val result = MoneyHandler().handle(
        rentField(None),
        state
      )

      result.get.players(0).money shouldBe 1500
      result.get.players(1).money shouldBe 1500

    "transfer negative rent from the visitor to the owner only" in:
      val state = initialState(position = 1).copy(propertyMap = Map(1 -> 2))

      val charged  = MoneyHandler().handle(rentField(Some(200)), state).get
      val positive = MoneyHandler().handle(rentField(Some(-200)), state).get

      charged.players(0).money shouldBe 1300
      charged.players(1).money shouldBe 1700
      positive shouldBe state

    "credit the current player for positive money events" in:
      val result = MoneyHandler().handle(
        moneyField(Some(200)),
        initialState()
      )

      result.get.players(0).money shouldBe 1700
      result.get.players(1).money shouldBe 1500

    "debit the current player for negative money events" in:
      val result = MoneyHandler().handle(
        moneyField(Some(-200)),
        initialState()
      )

      result.get.players(0).money shouldBe 1300
      result.get.players(1).money shouldBe 1500

    "not change money for zero money events" in:
      val result = MoneyHandler().handle(
        moneyField(Some(0)),
        initialState()
      )

      result.get.players(0).money shouldBe 1500
      result.get.players(1).money shouldBe 1500

    "not change money when money calculation returns None" in:
      val result = MoneyHandler().handle(
        moneyField(None),
        initialState()
      )

      result.get.players(0).money shouldBe 1500
      result.get.players(1).money shouldBe 1500
