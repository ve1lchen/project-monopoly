package model.undo.impl

import model.command.GameCommand
import model.state.State
import model.undo.UndoHistory

/** Stack-based implementation of command history.
  *
  * Uses two LIFO stacks containing command objects rather than game states
  * directly.
  *
  * Non-undoable state changes act as history barriers.
  *
  * History operations are not independently synchronized. Concurrent access
  * must be coordinated by the caller.
  */
private[undo] class UndoManager extends UndoHistory:

  private var undoStack: List[GameCommand] = Nil
  private var redoStack: List[GameCommand] = Nil

  override def doStep(command: GameCommand, state: State): Option[State] =
    command.execute(state) match
      case Some(updatedState) if command.hasChanged =>
        if command.isUndoable then record(command)
        else recordBarrier()

        Some(updatedState)

      case _ =>
        None

  /** Undoes the latest command if permitted. */
  override def undoStep(): Option[State] =
    undoStack match
      case head :: stack =>
        head
          .undo()
          .map: previousState =>
            undoStack = stack
            moveToRedo(head)
            previousState

      case _ =>
        None

  /** Restores the most recently undone command. */
  override def redoStep(): Option[State] =
    redoStack match
      case head :: stack =>
        head
          .redo()
          .map: updatedState =>
            redoStack = stack
            moveToUndo(head)
            updatedState

      case Nil =>
        None

  /** Indicates whether the latest command can be undone. */
  override def canUndo: Boolean =
    undoStack.nonEmpty

  /** Indicates whether a previously undone command is available. */
  override def canRedo: Boolean =
    redoStack.nonEmpty

  private def record(command: GameCommand): Unit =
    undoStack = command :: undoStack
    redoStack = Nil

  /** Discards history that must no longer be accessible after a successful
    * non-undoable action.
    */
  private def recordBarrier(): Unit =
    undoStack = Nil
    redoStack = Nil

  private def moveToRedo(command: GameCommand): Unit =
    redoStack = command :: redoStack

  private def moveToUndo(command: GameCommand): Unit =
    undoStack = command :: undoStack
