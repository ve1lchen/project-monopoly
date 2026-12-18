package view.gui.selection.impl

import view.gui.theme.GUITheme
import scala.swing.*

final private[selection] class PlayerNamePanel(
    private val theme: GUITheme = GUITheme.standard
):

  private val panel = new BoxPanel(Orientation.Vertical):
    background = theme.surface
    border = Swing.EmptyBorder(8, 12, 8, 12)
  panel.peer.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT)

  private var fields: Vector[TextField] = Vector.empty

  def setPlayerCount(count: Int): Unit =
    require(count >= 1, "Player count must be positive")

    panel.peer.removeAll()

    fields = Vector.tabulate(count)(createPlayerField)

    panel.revalidate()
    panel.repaint()

  private def createPlayerField(index: Int): TextField =
    val label = new Label(s"Player ${index + 1} name:")
    theme.styleBodyLabel(label)

    val field = new TextField(s"Player ${index + 1}", 15)
    theme.styleTextField(field)

    val row = new BoxPanel(Orientation.Horizontal):
      Seq(label, Swing.HStrut(8), field).foreach(component =>
        peer.add(component.peer)
      )
    row.peer.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT)
    row.peer.setMaximumSize(row.peer.getPreferredSize)

    panel.peer.add(row.peer)
    panel.peer.add(Swing.VStrut(6).peer)

    field

  def playerNames: Vector[String] =
    fields.map(_.text.trim)

  def component: Component =
    panel
