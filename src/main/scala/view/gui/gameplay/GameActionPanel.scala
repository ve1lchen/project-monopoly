package view.gui.gameplay

import controller.ViewState
import view.{Command, CommandHandler, StateRenderer}

import scala.swing.*
import scala.swing.event.ButtonClicked

private[gameplay] final class GameActionPanel(commandHandler: CommandHandler)
  extends FlowPanel(FlowPanel.Alignment.Left)() with StateRenderer:

  private val buttonEntries = Vector(
    Command.Roll -> new Button("Roll dice"),
    Command.Buy -> new Button("Buy property"),
    Command.EndTurn -> new Button("End turn"),
    Command.Undo -> new Button("Undo"),
    Command.Redo -> new Button("Redo")
  )

  private[gameplay] val buttons: Map[Command, Button] = buttonEntries.toMap

  buttonEntries.foreach { case (command, button) =>
    button.reactions += {
      case ButtonClicked(_) =>
        commandHandler.execute(command)
    }
    peer.add(button.peer)
  }

  override def render(viewState: ViewState): Unit =
    val state = viewState.gameState

    buttons(Command.Roll).enabled = state.canRoll
    buttons(Command.Buy).enabled = state.canBuy
    buttons(Command.EndTurn).enabled = state.canEnd
    buttons(Command.Undo).enabled = viewState.canUndo
    buttons(Command.Redo).enabled = viewState.canRedo
    
