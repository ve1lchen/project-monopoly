package model.undo

import model.command.GameCommand
import model.state.State
import model.undo.impl.UndoManager

/** Public contract for executing commands and managing their history.
  *
  * Returns state snapshots to the caller without directly modifying the
  * controller.
  */
trait UndoHistory:

  /** Executes a command against the supplied state.
    *
    * Records successful state-changing commands when undoable. Non-undoable
    * state changes clear the exising history. Failed or unchanged operations
    * preserve both history stacks.
    *
    * @param command
    *   the command to execute
    * @param state
    *   the current game state
    * @return
    *   the updated state, or None if no change is applied
    */
  def doStep(command: GameCommand, state: State): Option[State]

  /** Returns the previous state and moves the command to the redo history when
    * restoration succeeds.
    */
  def undoStep(): Option[State]

  /** Returns the resulting state of the most recently undone command and moves
    * it back to the undo history on success.
    */
  def redoStep(): Option[State]

  def canUndo: Boolean
  def canRedo: Boolean

/** Factory for creating independent command histories. */
object UndoHistory:

  /** Function type for injecting command history creation. */
  type Factory = () => UndoHistory

  /** Creates a new, empty command history. */
  def apply(): UndoHistory = new UndoManager
