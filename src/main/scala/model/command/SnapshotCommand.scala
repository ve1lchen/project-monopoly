package model.command

import model.state.State

/** Base implementation of snapshot-based commands.
  *
  * Concrete commands implement the action-specific operation through perform,
  * while snapshot handling remains centralized.
  *
  * Undo and redo return stored snapshots instead of executing inverse
  * operations or repeating the original action.
  */
abstract class SnapshotCommand extends GameCommand:

  private var before: Option[State] = None
  private var after: Option[State]  = None

  /** Calculates the result of the concrete game action.
    *
    * @param state
    *   the state on which the action operates
    * @return
    *   the resulting state, or None if the action fails or is not permitted
    */
  protected def perform(state: State): Option[State]

  /** Executes the action and captures its state snapshots.
    *
    * Repeated execution replaces the previously stored snapshots.
    */
  final override def execute(state: State): Option[State] =
    before = Some(state)

    val result = perform(state)
    after = result
    result

  /** Returns the state captured before execution, if available. */
  final override def undo(): Option[State] =
    before

  /** Returns the resulting state captured during execution, if available.
    */
  final override def redo(): Option[State] =
    after

  /** Compares the stored snapshots.
    *
    * A failed action may also produce unequal snapshots. The command history
    * must therefore verify that execution returned a resulting state before
    * recording the command.
    */
  override def hasChanged: Boolean =
    before != after
