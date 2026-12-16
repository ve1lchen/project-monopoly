package model.board

import model.board.*
import model.command.*
import model.data.*
import model.dice.*
import model.economy.*
import model.events.*
import model.setup.*
import model.state.*
import model.turn.*
import model.undo.*

import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec

class BoardSpec extends AnyWordSpec with Matchers:

  "A board" when:
    "set with values" should:
      val vec =
        Vector(StartField(100), FreeParkingField, ChestField, ChanceField)
      val board = Board(vec)

      "have the same fields" in:
        board.size shouldBe 4
        board.fields shouldBe vec
        for i <- vec.indices do board.getAbsolute(i) shouldBe Some(vec(i))

      "support circular get" in:
        for i <- vec.indices do board.get(i) shouldBe vec(i)
        for i <- vec.size until vec.size * 2 do
          board.get(i) shouldBe vec(i - vec.size)

      "wrap negative positions and reject invalid absolute positions" in:
        board.relativePosition(-1) shouldBe vec.size - 1
        board.get(-1) shouldBe vec.last
        board.getAbsolute(-1) shouldBe None
        board.getAbsolute(vec.size) shouldBe None

    "set with an empty field" should:
      "throw an IllegalArgumentException" in:
        val err = intercept[IllegalArgumentException]:
          Board(Vector[Field]())
        err.getMessage should include("A board cannot be empty.")

  "Board event handling" should:

    "not trigger a Start event when leaving Start" in:
      val events = StandardBoard.getEvents(0, 3)

      events.exists(_.isInstanceOf[StartField]) shouldBe false

    "trigger a Start event when passing Start" in:
      val events = StandardBoard.getEvents(38, 4)

      events.count(_.isInstanceOf[StartField]) shouldBe 1

    "trigger a Start event exactly once when landing on Start" in:
      val events = StandardBoard.getEvents(38, 2)

      events.count(_.isInstanceOf[StartField]) shouldBe 1

    "return passed events when landing on a field without enter events" in:
      val start = StartField(200)
      val board = Board(Vector[Field](start, FreeParkingField))

      board.getEvents(3, 2) shouldBe Vector(start)
