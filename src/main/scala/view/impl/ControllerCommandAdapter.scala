package view.impl

import controller.Controller
import view.{Command, CommandHandler}

final private[view] class ControllerCommandAdapter(controller: Controller)
    extends CommandHandler:
  def execute(command: Command): Option[String] =
    command match
      case Command.Roll =>
        controller.rollDice()
        None
      case Command.Buy     => controller.buyPropertyFeedback()
      case Command.EndTurn =>
        controller.endTurn()
        None
      case Command.Undo =>
        controller.undo()
        None
      case Command.Redo =>
        controller.redo()
        None
