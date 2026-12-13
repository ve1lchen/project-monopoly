package view.gui

import org.scalatest.BeforeAndAfterEach
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.gui.PlayerNamePanel

import java.awt.Color
import scala.compiletime.uninitialized
import scala.swing.*

class PlayerNamePanelSpec
  extends AnyWordSpec
    with Matchers
    with BeforeAndAfterEach:

  private var sut: PlayerNamePanel = uninitialized

  override def beforeEach(): Unit =
    sut = new PlayerNamePanel

  "PlayerNamePanel" should:
    "create a component with the expected background color" in:
      sut.component.background shouldBe new Color(30, 100, 70)

    "initially contain no player fields" in:
      sut.playerNames shouldBe Vector.empty

    "create exactly one player field when the count is one" in:
      sut.setPlayerCount(1)

      sut.playerNames shouldBe Vector("Player 1")

      val panel = sut.component.asInstanceOf[BoxPanel]

      panel.contents.size shouldBe 3
      panel.contents.head shouldBe a [Label]
      panel.contents(1) shouldBe a [TextField]
      panel.contents(2) shouldBe a [Component]

      val label = panel.contents.head.asInstanceOf[Label]
      val field = panel.contents(1).asInstanceOf[TextField]

      label.text shouldBe "Player 1 name:"
      label.foreground shouldBe Color.WHITE

      field.text shouldBe "Player 1"
      field.columns shouldBe 15

    "create the correct number of fields for multiple players" in:
      sut.setPlayerCount(3)

      sut.playerNames shouldBe Vector(
        "Player 1",
        "Player 2",
        "Player 3"
      )

      val panel = sut.component.asInstanceOf[BoxPanel]

      panel.contents.size shouldBe 9

      val labels = panel.contents
        .collect { case label: Label => label }

      val fields = panel.contents
        .collect { case field: TextField => field }

      labels.map(_.text) shouldBe Vector(
        "Player 1 name:",
        "Player 2 name:",
        "Player 3 name:"
      )

      labels.foreach(_.foreground shouldBe Color.WHITE)

      fields.map(_.text) shouldBe Vector(
        "Player 1",
        "Player 2",
        "Player 3"
      )

      fields.foreach(_.columns shouldBe 15)

    "place each label before its corresponding text field" in:
      sut.setPlayerCount(3)

      val panel = sut.component.asInstanceOf[BoxPanel]

      panel.contents.grouped(3).foreach { group =>
        group.size shouldBe 3
        group.head shouldBe a [Label]
        group(1) shouldBe a [TextField]
      }

    "insert a vertical strut of 10 pixels after every player field" in:
      sut.setPlayerCount(3)

      val panel = sut.component.asInstanceOf[BoxPanel]

      panel.contents.grouped(3).foreach { group =>
        val strut = group(2)

        strut.minimumSize.height shouldBe 10
        strut.preferredSize.height shouldBe 10
      }

    "return the current field values in player order" in:
      sut.setPlayerCount(3)

      val panel = sut.component.asInstanceOf[BoxPanel]

      val fields = panel.contents
        .collect { case field: TextField => field }

      fields.head.text = "Alice"
      fields(1).text = "Bob"
      fields(2).text = "Charlie"

      sut.playerNames shouldBe Vector("Alice", "Bob", "Charlie")

    "trim leading and trailing whitespace from player names" in:
      sut.setPlayerCount(3)

      val fields = sut.component.asInstanceOf[BoxPanel]
        .contents.collect { case field: TextField => field }

      fields.head.text = "  Alice  "
      fields(1).text = "\tBob\t"
      fields(2).text = " Charlie "

      sut.playerNames shouldBe Vector("Alice", "Bob", "Charlie")

    "return empty strings when player fields contain only whitespace" in:
      sut.setPlayerCount(2)

      val fields = sut.component.asInstanceOf[BoxPanel]
        .contents.collect { case field: TextField => field }

      fields.head.text = "   "
      fields(1).text = "\t\n"

      sut.playerNames shouldBe Vector("", "")

    "replace the previous fields when the player count increases" in:
      sut.setPlayerCount(2)

      val oldFields = sut.component.asInstanceOf[BoxPanel]
        .contents.collect { case field: TextField => field }

      oldFields.head.text = "Alice"
      oldFields(1).text = "Bob"

      sut.setPlayerCount(4)

      sut.playerNames shouldBe Vector(
        "Player 1",
        "Player 2",
        "Player 3",
        "Player 4"
      )

      val panel = sut.component.asInstanceOf[BoxPanel]

      panel.contents.size shouldBe 12
      panel.contents.collect { case _: TextField => 1 }.size shouldBe 4

    "replace the previous fields when the player count decreases" in:
      sut.setPlayerCount(4)
      sut.setPlayerCount(2)

      sut.playerNames shouldBe Vector("Player 1", "Player 2")

      val panel = sut.component.asInstanceOf[BoxPanel]

      panel.contents.size shouldBe 6
      panel.contents.collect { case _: TextField => 1 }.size shouldBe 2
      panel.contents.collect { case _: Label => 1 }.size shouldBe 2

    "discard previously entered names when the player count is updated" in:
      sut.setPlayerCount(2)

      val fields = sut.component.asInstanceOf[BoxPanel]
        .contents.collect { case field: TextField => field }

      fields.head.text = "Alice"
      fields(1).text = "Bob"

      sut.setPlayerCount(2)

      sut.playerNames shouldBe Vector("Player 1", "Player 2")

    "allow updating the player count repeatedly" in:
      sut.setPlayerCount(2)
      sut.setPlayerCount(5)
      sut.setPlayerCount(1)
      sut.setPlayerCount(3)

      sut.playerNames shouldBe Vector(
        "Player 1",
        "Player 2",
        "Player 3"
      )

      sut.component.asInstanceOf[BoxPanel].contents.size shouldBe 9

    "reject a player count of zero" in:
      val exception = intercept[IllegalArgumentException] {
        sut.setPlayerCount(0)
      }

      exception.getMessage should include("Player count must be positive")

    "reject negative player counts" in:
      val exception = intercept[IllegalArgumentException] {
        sut.setPlayerCount(-1)
      }

      exception.getMessage should include("Player count must be positive")

    "reject invalid updates without destroying the existing state" in:
      sut.setPlayerCount(2)

      val fields = sut.component.asInstanceOf[BoxPanel]
        .contents.collect { case field: TextField => field }

      fields.head.text = "Alice"
      fields(1).text = "Bob"

      intercept[IllegalArgumentException] {
        sut.setPlayerCount(0)
      }

      sut.playerNames shouldBe Vector("Alice", "Bob")

      val panel = sut.component.asInstanceOf[BoxPanel]
      panel.contents.size shouldBe 6

    "expose the same component instance on repeated calls" in:
      val first = sut.component
      val second = sut.component

      first should be theSameInstanceAs second

    "expose the component as a vertical BoxPanel" in:
      sut.component shouldBe a [BoxPanel]
