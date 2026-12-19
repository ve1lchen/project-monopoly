package model.undo

import model.command.GameCommand
import model.state.State
import model.undo.impl.UndoManager

trait UndoHistory:
  def doStep(command: GameCommand, state: State): Option[State]
  def undoStep(): Option[State]
  def redoStep(): Option[State]
  def canUndo: Boolean
  def canRedo: Boolean

object UndoHistory:
  type Factory = () => UndoHistory

  def apply(): UndoHistory = new UndoManager
