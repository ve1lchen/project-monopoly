package view

import controller.Controller

private[view] trait Command

private[view] object Command:
  case object Roll    extends Command
  case object Buy     extends Command
  case object EndTurn extends Command
  case object Undo    extends Command
  case object Redo    extends Command

private[view] trait CommandHandler:
  def execute(command: Command): Unit

private[view] object CommandHandler:
  def apply(controller: Controller): CommandHandler =
    new impl.ControllerCommandAdapter(controller)
