package view.gui

import view.gui.theme.GUITheme

import java.awt.{Color, Dimension, Font}
import javax.swing.JScrollBar
import scala.swing.{Button, ComboBox, Label, TextField}

final class DelegatingGUITheme(
    override val background: Color = GUITheme.standard.background,
    override val surface: Color = GUITheme.standard.surface
) extends GUITheme:

  private val standard = GUITheme.standard

  override def accent: Color             = standard.accent
  override def secondary: Color          = standard.secondary
  override def ink: Color                = standard.ink
  override def muted: Color              = standard.muted
  override def actionTeal: Color         = standard.actionTeal
  override def actionNeutral: Color      = standard.actionNeutral
  override def actionDisabled: Color     = standard.actionDisabled
  override def actionDisabledText: Color = standard.actionDisabledText
  override def scrollbarThumb: Color     = standard.scrollbarThumb
  override def tileProperty: Color       = standard.tileProperty
  override def tileChance: Color         = standard.tileChance
  override def tileTax: Color            = standard.tileTax
  override def tileNeutral: Color        = standard.tileNeutral
  override def tileEmpty: Color          = standard.tileEmpty

  override def bodyFont: Font           = standard.bodyFont
  override def buttonFont: Font         = standard.buttonFont
  override def sectionHeadingFont: Font = standard.sectionHeadingFont
  override def tileFont: Font           = standard.tileFont

  override def panelPadding: Int = standard.panelPadding
  override def rowGap: Int       = standard.rowGap

  override def styleHeading(label: Label, size: Int): Unit =
    standard.styleHeading(label, size)

  override def styleBodyLabel(label: Label): Unit =
    standard.styleBodyLabel(label)

  override def styleButton(
      button: Button,
      color: Color,
      size: Dimension
  ): Unit = standard.styleButton(button, color, size)

  override def styleComboBox[A](comboBox: ComboBox[A]): Unit =
    standard.styleComboBox(comboBox)

  override def styleTextField(field: TextField): Unit =
    standard.styleTextField(field)

  override def styleScrollBar(scrollBar: JScrollBar): Unit =
    standard.styleScrollBar(scrollBar)
