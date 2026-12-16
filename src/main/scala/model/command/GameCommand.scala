package model.command

import model.state.State

/** Represents an executable game action with undo and redo support. */
trait GameCommand:
  /** Returns whether state has changed. */
  def execute(state: State): Option[State]
  def undo(): Option[State]
  def redo(): Option[State]

  /** Indicates whether this command may be undone. */
  def isUndoable: Boolean = true

  /** Indicates whether execution changed the game state. */
  def hasChanged: Boolean
