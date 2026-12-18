package model.data

import model.board.*
import model.command.*
import model.data.*
import model.data.impl.GamePlayer
import model.dice.*
import model.economy.*
import model.events.*
import model.setup.*
import model.state.*
import model.turn.*
import model.undo.*
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class PlayerSpec extends AnyWordSpec with Matchers:

  "A model.Player" should:
    val player: Player = Player("Rene")
    "start with 1500 money" in:
      player.money shouldBe 1500

    "apply the default values to game players" in:
      val gamePlayer = GamePlayer("Rene")

      gamePlayer.money shouldBe 1500
      gamePlayer.position shouldBe 0
      gamePlayer.inJail shouldBe false
      gamePlayer.onVacation shouldBe false
      gamePlayer.isBankrupt shouldBe false
      gamePlayer.id shouldBe -1

    "start at position 0" in:
      player.position shouldBe 0

    "lose money while playing" in:
      val updated = player.pay(200)
      updated.money shouldBe 1300
      updated should not be player

    "receive money while playing" in:
      val updated = player.receive(200)
      updated.money shouldBe 1700
      updated should not be player

    "move while playing" in:
      val updated = player.changePosition(4)
      updated.position shouldBe 4

    "not lose money for zero payment" in:
      val updated = player.pay(0)
      updated.money shouldBe 1500
      updated should be theSameInstanceAs player

    "not receive money for zero receive" in:
      val updated = player.receive(0)
      updated.money shouldBe 1500
      updated should be theSameInstanceAs player

    "not receive money for negative receive" in:
      val updated = player.receive(-50)
      updated.money shouldBe 1500
      updated should be theSameInstanceAs player

    "not lose money for negative payment" in:
      val updated = player.pay(-50)
      updated.money shouldBe 1500
      updated should be theSameInstanceAs player
