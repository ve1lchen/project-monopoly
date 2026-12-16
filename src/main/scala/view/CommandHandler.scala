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
    new ControllerCommandAdapter(controller)

final private[view] class ControllerCommandAdapter(controller: Controller)
    extends CommandHandler:
  def execute(command: Command): Unit =
    command match
      case Command.Roll    => controller.rollDice()
      case Command.Buy     => controller.buyProperty()
      case Command.EndTurn => controller.endTurn()
      case Command.Undo    => controller.undo()
      case Command.Redo    => controller.redo()
