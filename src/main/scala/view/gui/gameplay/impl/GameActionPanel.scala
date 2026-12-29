package view.gui.gameplay.impl

import controller.viewstate.ViewState
import view.gui.theme.GUITheme
import view.{Command, CommandHandler, StateRenderer}

import java.awt.Dimension
import scala.swing.*
import scala.swing.event.ButtonClicked

final private[gameplay] class GameActionPanel(
    commandHandler: CommandHandler
)(using private val theme: GUITheme)
    extends GridPanel(0, 1)
    with StateRenderer:

  background = theme.background
  border = Swing.EmptyBorder(
    theme.panelPadding,
    theme.panelPadding,
    theme.panelPadding,
    theme.panelPadding
  )

  private val buttonEntries = Vector(
    Command.Roll    -> new Button("Roll dice"),
    Command.Buy     -> new Button("Buy property"),
    Command.EndTurn -> new Button("End turn"),
    Command.Undo    -> new Button("Undo"),
    Command.Redo    -> new Button("Redo")
  )

  private[gameplay] val buttons: Map[Command, Button] = buttonEntries.toMap

  private[gameplay] val statusLabel = new Label("")
  theme.styleBodyLabel(statusLabel)
  statusLabel.foreground = theme.secondary

  private val buttonColors = Map(
    Command.Roll    -> theme.accent,
    Command.Buy     -> theme.secondary,
    Command.EndTurn -> theme.actionTeal,
    Command.Undo    -> theme.actionNeutral,
    Command.Redo    -> theme.actionNeutral
  )

  buttonEntries.foreach { case (command, button) =>
    theme.styleButton(button, buttonColors(command), new Dimension(130, 40))

    button.reactions += { case ButtonClicked(_) =>
      commandHandler
        .execute(command)
        .foreach(statusLabel.text = _)
    }
    peer.add(button.peer)
  }
  peer.add(statusLabel.peer)

  override def render(viewState: ViewState): Unit =
    val state = viewState.gameState

    val enabledActions = Map(
      Command.Roll    -> state.canRoll,
      Command.Buy     -> state.canBuy,
      Command.EndTurn -> state.canEnd,
      Command.Undo    -> viewState.canUndo,
      Command.Redo    -> viewState.canRedo
    )

    enabledActions.foreach { case (command, enabled) =>
      val button = buttons(command)
      button.enabled = enabled
      button.background =
        if enabled then buttonColors(command) else theme.actionDisabled
      button.foreground =
        if enabled then theme.ink else theme.actionDisabledText
    }
