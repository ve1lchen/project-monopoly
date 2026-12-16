package model.command

import model.state.State

/** Base command that supports undo and redo by storing immutable game state
  * snapshots.
  *
  * Redo restores the resulting state instead of executing the original action
  * again.
  */
abstract class SnapshotCommand extends GameCommand:

  private var before: Option[State] = None
  private var after: Option[State]  = None

  /** Calculates the resulting state without modifying the controller. */
  protected def perform(state: State): Option[State]

  /** Executes the command and captures the resulting state. */
  final override def execute(state: State): Option[State] =
    before = Some(state)

    val result = perform(state)
    after = result
    result

  /** Restores the state before execution. */
  final override def undo(): Option[State] =
    before

  /** Restores the state after execution. */
  final override def redo(): Option[State] =
    after

  /** Indicates whether the command modified the game state.
    *
    * @return
    *   true if the game state has changed
    */
  override def hasChanged: Boolean =
    before != after
