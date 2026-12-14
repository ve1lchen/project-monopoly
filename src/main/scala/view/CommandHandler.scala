package view

import controller.Controller

private[view] enum Command:
  case Roll
  case Buy
  case EndTurn
  case Undo
  case Redo

private[view] trait CommandHandler:
  def execute(command: Command): Unit

private[view] object CommandHandler:
  def apply(controller: Controller): CommandHandler =
    new ControllerCommandAdapter(controller)

private[view] final class ControllerCommandAdapter(controller: Controller) extends CommandHandler:
  def execute(command: Command): Unit =
    command match
      case Command.Roll    => controller.rollDice()
      case Command.Buy     => controller.buyProperty()
      case Command.EndTurn => controller.endTurn()
      case Command.Undo    => controller.undo()
      case Command.Redo    => controller.redo()
      