package controller

import controller.ViewState
import model.data.ResultStatus
import model.dice.Dice
import model.state.State
import model.undo.UndoHistory

/** Public interface of the game controller component
  *
  * Provides access to the current game state and coordinates game actions,
  * command history and observer notifications without exposing the concrete
  * controller implementation.
  *
  * UI components can subscribe to state changes through the inherited observer
  * mechanism.
  */
trait Controller extends Observable:

  /** Dice provider used for rolls. */
  def dice: Dice

  /** Return the current game state snapshot. */
  def getState: State

  /** Rolls the dice if permitted by the current turn state.
    *
    * A successful roll clears the command history to prevent manipulation of
    * random outcomes.
    */
  def rollDice(): Unit

  /** Ends the current turn if permitted by the game rules. */
  def endTurn(): Unit

  /** Attempts to puchase the current player`s field
    *
    * @return
    *   the result of the purchase attempt
    */
  def buyProperty(): ResultStatus

  /** Restores the previous game state if undo is available. */
  def undo(): Unit

  def canUndo: Boolean

  /** Restores the result of the most recently undone command, if available
    */
  def redo(): Unit
  def canRedo: Boolean

  /** Returns a consistent snapshot of the game state and the availability of
    * undo and redo operations for UI rendering.
    */
  def getViewState: ViewState

/** Factory for creating controller instances. */
object Controller:

  /** Creates a controller with supplied dependencies
    *
    * @param initialState
    *   the initial game state
    * @param dice
    *   the dice provider
    * @param undoManager
    *   the command history implementation
    * @return
    *   a controller exposed through its public interface
    */
  def apply(
      initialState: State,
      dice: Dice = Dice(),
      undoManager: UndoHistory = UndoHistory()
  ): Controller =
    GameController(initialState, dice, undoManager)
