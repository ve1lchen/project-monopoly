package controller.command

import controller.GameController
import model.GameState

/** Base command that supports undo and redo by storing immutable game state
  * snapshots.
  *
  * Redo restores the resulting state instead of executing the original action
  * again.
  *
  * @param controller
  *   controller managing the game state
  */
abstract class SnapshotCommand(controller: GameController) extends GameCommand:

  private var before: Option[GameState] = None
  private var after: Option[GameState]  = None

  /** Performs the command-specific game action. */
  protected def perform(): Unit

  /** Executes the action and captures both state snapshots. */
  final override def execute(): Boolean =
    before = Some(controller.getState)
    perform()
    after = Some(controller.getState)
    hasChanged

  /** Restores the state before command execution. */
  final override def undo(): Unit =
    before.foreach(controller.restoreState)

  /** Restores the state after command execution. */
  final override def redo(): Unit =
    after.foreach(controller.restoreState)

  /** Indicates whether the command modified the game state.
    *
    * @return
    *   true if the game state has changed
    */
  override def hasChanged: Boolean =
    before != after
