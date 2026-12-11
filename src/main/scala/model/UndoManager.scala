package model

import model.command.GameCommand

/** Manages command history and coordinates undo and redo operations.
  *
  * Non-undoable commands act as history barriers. Commands that do not change
  * the game state are not recorded.
  */
class UndoManager:

  private var undoStack: List[GameCommand] = Nil
  private var redoStack: List[GameCommand] = Nil

  /**
   * Executes a command and records it only if it changes the game state.
   *
   * @return
   *   true if the command changed the game state
   */
  def doStep(command: GameCommand, state: GameState): Option[GameState] =
    command.execute(state) match
      case Some(updatedState) if command.hasChanged =>
        if command.isUndoable then
          undoStack = command :: undoStack
        else
          undoStack = Nil

        redoStack = Nil
        Some(updatedState)

      case _ =>
        None

  /** Undoes the latest command if permitted. */
  def undoStep(): Option[GameState] =
    undoStack match
      case head :: stack if head.isUndoable =>
        undoStack = stack
        redoStack = head :: redoStack
        head.undo()

      case _ =>
        None

  /** Restores the most recently undone command. */
  def redoStep(): Option[GameState] =
    redoStack match
      case head :: stack =>
        redoStack = stack
        undoStack = head :: undoStack
        head.redo()

      case Nil =>
        None

  /** Indicates whether the latest command can be undone. */
  def canUndo: Boolean =
    undoStack.headOption.exists(_.isUndoable)

  /** Indicates whether a previously undone command is available. */
  def canRedo: Boolean =
    redoStack.nonEmpty
