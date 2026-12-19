package view.gui.theme

import java.awt.{Color, Dimension, Font}
import javax.swing.JScrollBar
import scala.swing.{Button, ComboBox, Label, TextField}
import view.gui.theme.impl.StandardGUITheme

trait GUITheme:
  def background: Color
  def surface: Color
  def accent: Color
  def secondary: Color
  def ink: Color
  def muted: Color
  def actionTeal: Color
  def actionNeutral: Color
  def actionDisabled: Color
  def actionDisabledText: Color
  def scrollbarThumb: Color
  def tileProperty: Color
  def tileChance: Color
  def tileTax: Color
  def tileNeutral: Color
  def tileEmpty: Color

  def bodyFont: Font
  def buttonFont: Font
  def sectionHeadingFont: Font
  def tileFont: Font

  def panelPadding: Int
  def rowGap: Int

  def styleHeading(label: Label, size: Int): Unit
  def styleBodyLabel(label: Label): Unit
  def styleButton(
      button: Button,
      color: Color,
      size: Dimension = new Dimension(200, 40)
  ): Unit
  def styleComboBox[A](comboBox: ComboBox[A]): Unit
  def styleTextField(field: TextField): Unit
  def styleScrollBar(scrollBar: JScrollBar): Unit

object GUITheme:
  def standard: GUITheme = StandardGUITheme
