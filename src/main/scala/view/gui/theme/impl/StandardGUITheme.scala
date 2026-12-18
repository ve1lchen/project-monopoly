package view.gui.theme.impl

import java.awt.{Adjustable, Color, Dimension, Font}
import javax.swing.{BorderFactory, JButton, JScrollBar}
import javax.swing.plaf.basic.BasicScrollBarUI
import scala.swing.{Button, ComboBox, Label, TextField}
import view.gui.theme.GUITheme

private[theme] object StandardGUITheme extends GUITheme:
  override val background: Color         = new Color(20, 77, 65)
  override val surface: Color            = new Color(255, 246, 220)
  override val accent: Color             = new Color(255, 202, 70)
  override val secondary: Color          = new Color(239, 112, 91)
  override val ink: Color                = new Color(30, 55, 49)
  override val muted: Color              = new Color(207, 224, 204)
  override val actionTeal: Color         = new Color(173, 216, 203)
  override val actionNeutral: Color      = new Color(232, 237, 221)
  override val actionDisabled: Color     = new Color(91, 112, 102)
  override val actionDisabledText: Color = surface
  override val scrollbarThumb: Color     = new Color(78, 116, 102)
  override val tileProperty: Color       = new Color(247, 224, 164)
  override val tileChance: Color         = new Color(169, 220, 211)
  override val tileTax: Color            = new Color(246, 190, 169)
  override val tileNeutral: Color        = new Color(235, 238, 219)
  override val tileEmpty: Color          = new Color(211, 226, 205)

  override val bodyFont: Font           = new Font("Arial", Font.PLAIN, 14)
  override val buttonFont: Font         = new Font("Arial", Font.BOLD, 15)
  override val sectionHeadingFont: Font = new Font("Arial", Font.BOLD, 20)
  override val tileFont: Font           = new Font("SansSerif", Font.BOLD, 9)

  override val panelPadding: Int = 14
  override val rowGap: Int       = 6

  override def styleHeading(label: Label, size: Int): Unit =
    label.font = new Font("Arial", Font.BOLD, size)
    label.foreground = accent

  override def styleBodyLabel(label: Label): Unit =
    label.font = bodyFont
    label.foreground = ink

  override def styleButton(
      button: Button,
      color: Color,
      size: Dimension
  ): Unit =
    javax.swing.UIManager.put("Button.disabledText", actionDisabledText)
    button.peer.updateUI()
    button.font = buttonFont
    button.background = color
    button.foreground = ink
    button.peer.setOpaque(true)
    button.peer.setContentAreaFilled(true)
    button.peer.setFocusPainted(false)
    button.peer.setBorderPainted(false)
    button.peer.setBorder(
      BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(ink, 1),
        BorderFactory.createEmptyBorder(8, 18, 8, 18)
      )
    )
    button.peer.setPreferredSize(size)

  override def styleComboBox[A](comboBox: ComboBox[A]): Unit =
    comboBox.font = bodyFont
    comboBox.background = Color.WHITE
    comboBox.foreground = ink
    comboBox.peer.setOpaque(true)
    comboBox.peer.setBorder(BorderFactory.createLineBorder(ink, 1))

  override def styleTextField(field: TextField): Unit =
    field.font = bodyFont
    field.background = Color.WHITE
    field.foreground = ink
    field.peer.setOpaque(true)
    field.peer.setBorder(
      BorderFactory.createCompoundBorder(
        BorderFactory.createLineBorder(ink, 1),
        BorderFactory.createEmptyBorder(2, 6, 2, 6)
      )
    )

  override def styleScrollBar(scrollBar: JScrollBar): Unit =
    scrollBar.setUI(new BasicScrollBarUI:
      override protected def configureScrollBarColors(): Unit =
        thumbColor = scrollbarThumb
        trackColor = background

      override protected def createDecreaseButton(orientation: Int): JButton =
        scrollBarButton
      override protected def createIncreaseButton(orientation: Int): JButton =
        scrollBarButton)

    val size =
      if scrollBar.getOrientation == Adjustable.VERTICAL then
        new Dimension(8, 48)
      else new Dimension(48, 8)
    scrollBar.setPreferredSize(size)
    scrollBar.setBackground(background)
    scrollBar.setBorder(BorderFactory.createEmptyBorder())

  private def scrollBarButton: JButton =
    val button = new JButton
    val size   = new Dimension(0, 0)
    button.setPreferredSize(size)
    button.setMinimumSize(size)
    button.setMaximumSize(size)
    button.setFocusable(false)
    button
