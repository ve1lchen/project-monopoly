package view.console.gameplay

import view.Command

private[gameplay] object ConsoleCommandParser:

  def parse(input: String): Option[Command] =
    input match
      case "1" => Some(Command.Roll)
      case "2" => Some(Command.Buy)
      case "3" => Some(Command.EndTurn)
      case "4" => Some(Command.Undo)
      case "5" => Some(Command.Redo)
      case _   => None
      