package view.gui.selection

import java.awt.Color
import scala.swing.*

private[selection] final class PlayerNamePanel:

  private val panel = new BoxPanel(Orientation.Vertical):
    background = new Color(30, 100, 70)

  private var fields: Vector[TextField] = Vector.empty

  def setPlayerCount(count: Int): Unit =
    require(count >= 1, "Player count must be positive")

    panel.peer.removeAll()

    fields = Vector.tabulate(count)(createPlayerField)

    panel.revalidate()
    panel.repaint()

  private def createPlayerField(index: Int): TextField =
    val label = new Label(s"Player ${index + 1} name:")
    label.foreground = Color.WHITE

    val field = new TextField(s"Player ${index + 1}", 15)

    Seq(
      label,
      field,
      Swing.VStrut(10)
    ).foreach(component => panel.peer.add(component.peer))

    field

  def playerNames: Vector[String] =
    fields.map(_.text.trim)

  def component: Component =
    panel
