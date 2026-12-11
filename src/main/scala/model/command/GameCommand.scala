package model.command

import model.GameState

/** Represents an executable game action with undo and redo support. */
trait GameCommand:
  /** Returns whether state has changed.*/
  def execute(state: GameState): Option[GameState]
  def undo(): Option[GameState]
  def redo(): Option[GameState]

  /** Indicates whether this command may be undone. */
  def isUndoable: Boolean = true

  /** Indicates whether execution changed the game state. */
  def hasChanged: Boolean
