package view.impl

import controller.Controller
import view.{Command, CommandHandler}

final private[view] class ControllerCommandAdapter(controller: Controller)
    extends CommandHandler:
  def execute(command: Command): Unit =
    command match
      case Command.Roll    => controller.rollDice()
      case Command.Buy     => controller.buyProperty()
      case Command.EndTurn => controller.endTurn()
      case Command.Undo    => controller.undo()
      case Command.Redo    => controller.redo()
