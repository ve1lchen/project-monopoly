package view.console.selection

trait ConsoleSelectionReader:
  def read(prompt: String): String
