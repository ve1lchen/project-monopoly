package controller.command

/** Represents an executable game action with undo and redo support. */
trait GameCommand:
  /** Returns whether state has changed.*/
  def execute(): Boolean
  def undo(): Unit
  def redo(): Unit = execute()

  /** Indicates whether this command may be undone. */
  def isUndoable: Boolean = true

  /** Indicates whether execution changed the game state. */
  def hasChanged: Boolean
