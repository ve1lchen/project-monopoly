
package view

import java.awt.Color
import scala.swing._

final class PlayerNamePanel:

  private val panel = new BoxPanel(Orientation.Vertical):
    background = new Color(30, 100, 70)

  private var fields: Vector[TextField] = Vector.empty

  def updatePlayerCount(count: Int): Unit =
    require(count >= 1, "Player count must be positive")

    panel.contents.clear()

    fields = Vector.tabulate(count) { i =>
      val nameLabel = new Label(s"Player ${i + 1} name:"):
        foreground = Color.WHITE

      val nameField = new TextField(s"Player ${i + 1}", 15)

      panel.contents += nameLabel
      panel.contents += nameField
      panel.contents += Swing.VStrut(10)

      nameField
    }

    panel.revalidate()
    panel.repaint()

  def getNames: Vector[String] =
    fields.map(_.text.trim)

  def component: Component =
    panel
