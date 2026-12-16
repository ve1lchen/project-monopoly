package model.undo

import model.command.GameCommand
import model.state.State

trait UndoHistory:
  def doStep(command: GameCommand, state: State): Option[State]
  def undoStep(): Option[State]
  def redoStep(): Option[State]
  def canUndo: Boolean
  def canRedo: Boolean

object UndoHistory:
  def apply(): UndoHistory = new UndoManager

/** Manages command history and coordinates undo and redo operations.
  *
  * Non-undoable commands act as history barriers. Commands that do not change
  * the game state are not recorded.
  */
private[model] class UndoManager extends UndoHistory:

  private var undoStack: List[GameCommand] = Nil
  private var redoStack: List[GameCommand] = Nil

  /** Executes a command and records it only if it changes the game state.
    *
    * @return
    *   true if the command changed the game state
    */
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

  private def recordBarrier(): Unit =
    undoStack = Nil
    redoStack = Nil

  private def moveToRedo(command: GameCommand): Unit =
    redoStack = command :: redoStack

  private def moveToUndo(command: GameCommand): Unit =
    undoStack = command :: undoStack
