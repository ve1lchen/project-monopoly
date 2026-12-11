package model.command

import model.GameState

/** Base command that supports undo and redo by storing immutable game state
  * snapshots.
  *
  * Redo restores the resulting state instead of executing the original action
  * again.*/
abstract class SnapshotCommand extends GameCommand:

  private var before: Option[GameState] = None
  private var after: Option[GameState]  = None

  /** Calculates the resulting state without modifying the controller. */
  protected def perform(state: GameState): Option[GameState]

  /** Executes the command and captures the resulting state. */
  final override def execute(state: GameState): Option[GameState] =
    before = Some(state)

    val result = perform(state)
    after = result
    result

  /** Restores the state before execution. */
  final override def undo(): Option[GameState] =
    before

  /** Restores the state after execution. */
  final override def redo(): Option[GameState] =
    after

  /** Indicates whether the command modified the game state.
    *
    * @return
    *   true if the game state has changed
    */
  override def hasChanged: Boolean =
    before != after
