package model

import model.MoneyField
import model.events.MoneyHandler
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class MoneyEventSpec extends AnyWordSpec with Matchers:

  private def initialState(position: Int = 0): GameState =
    GameState(
      players = Vector(
        Player("Alice", position = position, id = 1),
        Player("Bob", id = 2)
      )
    )

  "Money events" should:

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

  "MoneyHandler" should :

    "credit the current player for a positive money event" in :
      val state = initialState()
      val field: MoneyField =
        (_, _) => Some(200)

      val result = MoneyHandler().handle(field, state)

      result.get.players(0).money shouldBe 1700
      result.get.players(1).money shouldBe 1500

    "debit the current player for a negative money event" in :
      val state = initialState()
      val field: MoneyField =
        (_, _) => Some(-200)

      val result = MoneyHandler().handle(field, state)

      result.get.players(0).money shouldBe 1300
      result.get.players(1).money shouldBe 1500

    "not change money when a money event returns None" in :
      val state = initialState()
      val field: MoneyField =
        (_, _) => None

      val result = MoneyHandler().handle(field, state)

      result.get.players(0).money shouldBe 1500
      result.get.players(1).money shouldBe 1500

    "not change money when a money event returns zero" in :
      val state = initialState()
      val field: MoneyField =
        (_, _) => Some(0)

      val result = MoneyHandler().handle(field, state)

      result.get.players(0).money shouldBe 1500
      result.get.players(1).money shouldBe 1500

    "not change money when a rent event calculates to zero" in :
      val state = initialState().copy(
        propertyMap = Map(0 -> 2)
      )

      val field = new RentField[Any]:
        override val rentStrategy: RentStrategy = (_, _) => Some(0)

      val result = MoneyHandler().handle(field, state)

      result.get.players(0).money shouldBe 1500
      result.get.players(1).money shouldBe 1500

    "not change money for an unsupported field" in :
      val result = MoneyHandler().handle(ChanceField, initialState())
      result shouldBe None
