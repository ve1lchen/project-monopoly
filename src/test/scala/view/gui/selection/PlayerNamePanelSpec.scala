package view.gui.selection

import configuration.DefaultConfiguration.given
import view.gui.selection.impl.*

import org.scalatest.BeforeAndAfterEach
import org.scalatest.matchers.should.Matchers
import org.scalatest.wordspec.AnyWordSpec
import view.gui.theme.GUITheme

import java.awt.Dimension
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
      sut.component.background shouldBe GUITheme.standard.surface

    "initially contain no player fields" in:
      sut.playerNames shouldBe Vector.empty

    "create exactly one player field when the count is one" in:
      sut.setPlayerCount(1)

      sut.playerNames shouldBe Vector("Player 1")

      val panel = sut.component.asInstanceOf[BoxPanel]

      panel.contents.size shouldBe 2
      panel.contents.head shouldBe a[BoxPanel]
      panel.contents(1) shouldBe a[Component]

      val row = panel.contents.head.asInstanceOf[BoxPanel]
      row.contents.size shouldBe 3
      val label = row.contents.head.asInstanceOf[Label]
      val field = row.contents(2).asInstanceOf[TextField]

      label.text shouldBe "Player 1 name:"
      label.foreground shouldBe GUITheme.standard.ink

      field.text shouldBe "Player 1"
      field.columns shouldBe 15
      field.background shouldBe java.awt.Color.WHITE
      field.foreground shouldBe GUITheme.standard.ink

    "create the correct number of fields for multiple players" in:
      sut.setPlayerCount(3)

      sut.playerNames shouldBe Vector(
        "Player 1",
        "Player 2",
        "Player 3"
      )

      val panel = sut.component.asInstanceOf[BoxPanel]

      panel.contents.size shouldBe 6

      val labels = playerRows(panel).flatMap(_.contents.collect {
        case label: Label => label
      })

      val fields = playerFields(panel)

      labels.map(_.text) shouldBe Vector(
        "Player 1 name:",
        "Player 2 name:",
        "Player 3 name:"
      )

      labels.foreach(_.foreground shouldBe GUITheme.standard.ink)

      fields.map(_.text) shouldBe Vector(
        "Player 1",
        "Player 2",
        "Player 3"
      )

      fields.foreach(_.columns shouldBe 15)

    "place each label before its corresponding text field" in:
      sut.setPlayerCount(3)

      val panel = sut.component.asInstanceOf[BoxPanel]

      playerRows(panel).foreach { row =>
        row.contents.size shouldBe 3
        row.contents.head shouldBe a[Label]
        row.contents(1) shouldBe a[Component]
        row.contents(2) shouldBe a[TextField]
      }

    "center each player name row horizontally" in:
      sut.setPlayerCount(3)
      val panel = sut.component.asInstanceOf[BoxPanel]
      panel.peer.setSize(new Dimension(400, 200))
      panel.peer.doLayout()

      playerRows(panel).foreach { row =>
        math.abs(
          (row.peer.getX + row.peer.getWidth / 2) - panel.peer.getWidth / 2
        ) should be <= 5
      }

    "insert a vertical strut of 6 pixels after every player field" in:
      sut.setPlayerCount(3)

      val panel = sut.component.asInstanceOf[BoxPanel]

      panel.contents.grouped(2).foreach { group =>
        val strut = group(1)

        strut.minimumSize.height shouldBe 6
        strut.preferredSize.height shouldBe 6
      }

    "return the current field values in player order" in:
      sut.setPlayerCount(3)

      val panel = sut.component.asInstanceOf[BoxPanel]

      val fields = playerFields(panel)

      fields.head.text = "Alice"
      fields(1).text = "Bob"
      fields(2).text = "Charlie"

      sut.playerNames shouldBe Vector("Alice", "Bob", "Charlie")

    "trim leading and trailing whitespace from player names" in:
      sut.setPlayerCount(3)

      val fields = playerFields(sut.component.asInstanceOf[BoxPanel])

      fields.head.text = "  Alice  "
      fields(1).text = "\tBob\t"
      fields(2).text = " Charlie "

      sut.playerNames shouldBe Vector("Alice", "Bob", "Charlie")

    "return empty strings when player fields contain only whitespace" in:
      sut.setPlayerCount(2)

      val fields = playerFields(sut.component.asInstanceOf[BoxPanel])

      fields.head.text = "   "
      fields(1).text = "\t\n"

      sut.playerNames shouldBe Vector("", "")

    "replace the previous fields when the player count increases" in:
      sut.setPlayerCount(2)

      val oldFields = playerFields(sut.component.asInstanceOf[BoxPanel])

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

      panel.contents.size shouldBe 8
      playerFields(panel).size shouldBe 4

    "replace the previous fields when the player count decreases" in:
      sut.setPlayerCount(4)
      sut.setPlayerCount(2)

      sut.playerNames shouldBe Vector("Player 1", "Player 2")

      val panel = sut.component.asInstanceOf[BoxPanel]

      panel.contents.size shouldBe 4
      playerFields(panel).size shouldBe 2
      playerRows(panel)
        .flatMap(_.contents.collect { case _: Label => 1 })
        .size shouldBe 2

    "discard previously entered names when the player count is updated" in:
      sut.setPlayerCount(2)

      val fields = playerFields(sut.component.asInstanceOf[BoxPanel])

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

      sut.component.asInstanceOf[BoxPanel].contents.size shouldBe 6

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

      val fields = playerFields(sut.component.asInstanceOf[BoxPanel])

      fields.head.text = "Alice"
      fields(1).text = "Bob"

      intercept[IllegalArgumentException] {
        sut.setPlayerCount(0)
      }

      sut.playerNames shouldBe Vector("Alice", "Bob")

      val panel = sut.component.asInstanceOf[BoxPanel]
      panel.contents.size shouldBe 4

    "expose the same component instance on repeated calls" in:
      val first  = sut.component
      val second = sut.component

      first should be theSameInstanceAs second

    "expose the component as a vertical BoxPanel" in:
      sut.component shouldBe a[BoxPanel]

  private def playerRows(panel: BoxPanel): Vector[BoxPanel] =
    panel.contents.collect { case row: BoxPanel => row }.toVector

  private def playerFields(panel: BoxPanel): Vector[TextField] =
    playerRows(panel).flatMap(_.contents.collect { case field: TextField =>
      field
    })
