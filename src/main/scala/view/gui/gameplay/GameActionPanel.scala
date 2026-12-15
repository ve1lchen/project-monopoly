package view.gui.gameplay

import controller.ViewState
import view.{Command, CommandHandler, StateRenderer}
import view.gui.GUITheme

import java.awt.Dimension
import scala.swing.*
import scala.swing.event.ButtonClicked

final private[gameplay] class GameActionPanel(commandHandler: CommandHandler)
    extends GridPanel(0, 1)
    with StateRenderer:

  background = GUITheme.background
  border = Swing.EmptyBorder(
    GUITheme.panelPadding,
    GUITheme.panelPadding,
    GUITheme.panelPadding,
    GUITheme.panelPadding
  )

  private val buttonEntries = Vector(
    Command.Roll    -> new Button("Roll dice"),
    Command.Buy     -> new Button("Buy property"),
    Command.EndTurn -> new Button("End turn"),
    Command.Undo    -> new Button("Undo"),
    Command.Redo    -> new Button("Redo")
  )

  private[gameplay] val buttons: Map[Command, Button] = buttonEntries.toMap

  private val buttonColors = Map(
    Command.Roll    -> GUITheme.accent,
    Command.Buy     -> GUITheme.secondary,
    Command.EndTurn -> GUITheme.actionTeal,
    Command.Undo    -> GUITheme.actionNeutral,
    Command.Redo    -> GUITheme.actionNeutral
  )

  buttonEntries.foreach { case (command, button) =>
    GUITheme.styleButton(button, buttonColors(command), new Dimension(130, 40))

    button.reactions += { case ButtonClicked(_) =>
      commandHandler.execute(command)
    }
    peer.add(button.peer)
  }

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
        if enabled then buttonColors(command) else GUITheme.actionDisabled
      button.foreground =
        if enabled then GUITheme.ink else GUITheme.actionDisabledText
    }
