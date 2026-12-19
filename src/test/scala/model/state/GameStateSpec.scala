package model.state

import model.board.*
import model.command.*
import model.data.*
import model.data.ResultStatus.*
import model.dice.*
import model.economy.*
import model.events.*
import model.setup.*
import model.state.*
import model.state.impl.GameState
import model.turn.*
import model.undo.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class GameStateSpec extends AnyWordSpec with Matchers:
  private given eventHandler: EventHandler = EventHandler()

  val players: Vector[Player] = Vector(
    Player("Bob"),
    Player("Rene"),
    Player("Alice")
  )
  val state = GameState(
    players = players,
    propertyMap = Map.empty
  )

  private def purchaseState(
      player: Player = Player("Alice", money = 1000, position = 1, id = 1),
      isGameOver: Boolean = false,
      propertyMap: Map[Int, Int] = Map.empty
  ): GameState =
    GameState(
      players = Vector(player, Player("Bob", id = 2)),
      isGameOver = isGameOver,
      propertyMap = propertyMap
    )

  "A model.GameState" should:

    "switch to the next player" in:
      val updated = state.nextTurn(false)
      updated.currentPlayerIndex shouldBe 1
      updated.turnState shouldBe AwaitingRollState

    "keep the current player on double" in:
      val updated = state.nextTurn(true)
      updated.currentPlayerIndex shouldBe 0

    "wrap around to the first player" in:
      val lastState = state.copy(currentPlayerIndex = 2)
      val updated   = lastState.nextTurn(false)
      updated.currentPlayerIndex shouldBe 0

    "move the current player" in:
      val updated = state.movePlayer((4, 4))
      updated.players(0).position shouldBe 8
      updated.lastRoll shouldBe Some((0, (4, 4)))
      updated.turnState shouldBe AwaitingActionState

    "check if the game is over" in:
      val bankruptedPlayers =
        Vector(Player("Alice", isBankrupt = true), Player("Bob"))
      val stateBankrupts =
        State(players = bankruptedPlayers, propertyMap = Map.empty)
      val updated = stateBankrupts.checkGameOver
      updated.isGameOver shouldBe true

    "keep the game going while at least two players are solvent" in:
      val stateWithTwoActivePlayers = State(
        players = Vector(
          Player("Alice"),
          Player("Bob"),
          Player("Charlie", isBankrupt = true)
        )
      )

      stateWithTwoActivePlayers.checkGameOver.isGameOver shouldBe false

  "GameState.buyProperty" should:
    "buy the current field and charge its price without changing the original state" in:
      val original = purchaseState()

      val result = original.buyProperty()

      result shouldBe Right(
        original.copy(
          players = original.players.updated(0, original.players(0).pay(60)),
          propertyMap = Map(1 -> 1)
        )
      )
      original.players(0).money shouldBe 1000
      original.propertyMap shouldBe empty

    "buy the requested field for the requested player" in:
      val original = GameState(
        players = Vector(
          Player("Alice", money = 1000, id = 1),
          Player("Bob", money = 200, id = 2)
        )
      )

      val result = original.buyProperty(playerIndex = 1, fieldId = 5)

      result shouldBe Right(
        original.copy(
          players = original.players.updated(1, original.players(1).pay(200)),
          propertyMap = Map(5 -> 2)
        )
      )

    "reject a purchase after the game is over" in:
      purchaseState(isGameOver = true).buyProperty() shouldBe Left(GameOver)

    "reject a purchase by a bankrupt player" in:
      val bankrupt = Player("Alice", position = 1, isBankrupt = true, id = 1)

      purchaseState(player = bankrupt).buyProperty() shouldBe Left(
        PlayerBankrupt
      )

    "reject a property already owned by the current player" in:
      purchaseState(propertyMap = Map(1 -> 1)).buyProperty() shouldBe Left(
        OwnerIsYou
      )

    "reject a property owned by another player" in:
      purchaseState(propertyMap = Map(1 -> 2)).buyProperty() shouldBe Left(
        AlreadyOwned
      )

    "reject a property the player cannot afford" in:
      val player = Player("Alice", money = 59, position = 1, id = 1)

      purchaseState(player = player).buyProperty() shouldBe Left(
        InsufficientFunds
      )

    "reject a field that is not purchasable" in:
      val player = Player("Alice", id = 1)

      purchaseState(player = player).buyProperty() shouldBe Left(NotPurchasable)

  "GameState.canBuy" should:
    "allow buying an unowned property when the player has exactly enough money" in:
      val player = Player("Alice", money = 60, position = 1, id = 1)

      purchaseState(player = player).canBuy shouldBe true

    "reject purchases when the player is ineligible" in:
      val bankruptPlayer = Player(
        "Alice",
        money = 1000,
        position = 1,
        isBankrupt = true,
        id = 1
      )
      val poorPlayer        = Player("Alice", money = 59, position = 1, id = 1)
      val nonPropertyPlayer = Player("Alice", id = 1)

      Vector(
        purchaseState(isGameOver = true),
        purchaseState(player = bankruptPlayer),
        purchaseState(propertyMap = Map(1 -> 2)),
        purchaseState(player = poorPlayer),
        purchaseState(player = nonPropertyPlayer)
      ).foreach(_.canBuy shouldBe false)
