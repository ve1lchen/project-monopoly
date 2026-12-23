package model.command

import model.state.State

/** Represents a game action that can participate in command history.
  *
  * Commands operate on game states without directly modifying the controller.
  */
trait GameCommand:
  /** Executes the action against the supplied state.
    *
    * @param state
    *   the state before execution
    * @return
    *   the resulting state, or None if the action fails or not permitted
    */
  def execute(state: State): Option[State]

  /** Return the state to restore when undoing the command. */
  def undo(): Option[State]

  /** Returns the state to restore when redoing the command. */
  def redo(): Option[State]

  /** Indicates whether this command may be recorderd for undo.
    *
    * Non-undoable state-changing commands act as history barriers.
    */
  def isUndoable: Boolean = true

  /** Indicates whether the command produced a state change */
  def hasChanged: Boolean
