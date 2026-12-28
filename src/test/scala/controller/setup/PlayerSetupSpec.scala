package controller.setup

import configuration.DefaultConfiguration.given
import model.data.Player
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class PlayerSetupSpec extends AnyWordSpec with Matchers:
  private val invalidCountMessage = "Players count must be from 2 to 4."
  private val emptyNameMessage    = "Player names must not be empty."
  private val playerSetup         = PlayerSetup()

  private def namesOf(count: Int): Vector[String] =
    Vector.tabulate(count)(i => s"Player $i")

  "PlayerSetup" should:
    "accept counts from 2 to 4 and reject counts outside that range" in:
      for count <- 2 to 4 do playerSetup.isValidPlayerCount(count) shouldBe true
      for count <- Vector(-1, 0, 1, 5) do
        playerSetup.isValidPlayerCount(count) shouldBe false

    "reject invalid player counts with an error message" in:
      for count <- Vector(0, 1, 5) do
        playerSetup.createPlayers(namesOf(count)) shouldBe Left(
          invalidCountMessage
        )

    "reject empty and blank names" in:
      for blank <- Vector("", " ", "   ") do
        playerSetup.createPlayers(Vector("Alice", blank)) shouldBe
          Left(emptyNameMessage)

    "check the player count before the names" in:
      playerSetup.createPlayers(Vector(" ")) shouldBe Left(invalidCountMessage)

    "create players with sequential IDs" in:
      val selected =
        playerSetup.createPlayers(Vector("Alice", "Renee")).toOption.get

      SelectedPlayersHandle.toModelPlayers(selected) shouldBe
        Vector(Player(name = "Alice", id = 0), Player(name = "Renee", id = 1))

    "use the configured player factory" in:
      var playersCreated   = 0
      given Player.Factory =
        (name, money, position, inJail, onVacation, isBankrupt, id) =>
          playersCreated += 1
          Player(name, money, position, inJail, onVacation, isBankrupt, id)

      val selected =
        PlayerSetup().createPlayers(Vector("Alice", "Renee")).toOption.get

      SelectedPlayersHandle.toModelPlayers(selected) shouldBe
        Vector(Player(name = "Alice", id = 0), Player(name = "Renee", id = 1))
      playersCreated shouldBe 2
