package view

import controller.Controller

enum Command:
  case Roll
  case Buy
  case EndTurn
  case Undo
  case Redo

final class CommandHandler(controller: Controller):

  def execute(command: Command): Unit =
    command match
      case Command.Roll    => controller.rollDice()
      case Command.Buy     => controller.buyProperty()
      case Command.EndTurn => controller.endTurn()
      case Command.Undo    => controller.undo()
      case Command.Redo    => controller.redo()
      