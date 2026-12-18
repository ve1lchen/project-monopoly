package controller

import controller.ViewState
import model.data.ResultStatus
import model.dice.Dice
import model.state.State
import model.undo.UndoHistory
import scala.annotation.targetName

trait Controller extends Observable:
  def dice: Dice
  def getState: State
  def rollDice(): Unit
  def endTurn(): Unit
  def buyProperty(): ResultStatus
  def undo(): Unit
  def canUndo: Boolean
  def redo(): Unit
  def canRedo: Boolean
  def getViewState: ViewState

object Controller:
  def apply(initialState: State)(using dice: Dice): Controller =
    impl.GameController(initialState, dice, UndoHistory())

  @targetName("applyWithDice")
  def apply(initialState: State, dice: Dice): Controller =
    impl.GameController(initialState, dice, UndoHistory())

  def apply(initialState: State, undoManager: UndoHistory)(using
      dice: Dice
  ): Controller =
    impl.GameController(initialState, dice, undoManager)

  def apply(
      initialState: State,
      dice: Dice,
      undo: UndoHistory
  ): Controller =
    impl.GameController(initialState, dice, undo)
