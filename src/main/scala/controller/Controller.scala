package controller

import controller.ViewState
import model.data.ResultStatus
import model.dice.Dice
import model.events.EventHandler
import model.state.State
import model.undo.UndoHistory
import scala.annotation.targetName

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

  /** Returns the current game state snapshot. */
  def getState: State

  /** Rolls the dice if permitted by the current turn state.
    *
    * A successful roll clears the command history to prevent manipulation of
    * random outcomes.
    */
  def rollDice(): Unit

  /** Ends the current turn if permitted by the game rules. */
  def endTurn(): Unit

  /** Attempts to purchase the current player's field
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

/** Factory for creating controller instances.
  *
  * Supports explicit dependency injection and context-provided dependencies
  * through Scala 3 using clauses.
  */
object Controller:

  /** Function type for constructing a fully configured controller. */
  type Factory = (State, Dice, UndoHistory, EventHandler) => Controller

  /** Creates a controller using context-provided dependencies.
    *
    * The command history is obtained from the supplied history factory.
    */
  def apply(initialState: State)(using
      dice: Dice,
      undoHistoryFactory: UndoHistory.Factory,
      eventHandler: EventHandler
  ): Controller =
    impl.GameController(
      initialState,
      dice,
      undoHistoryFactory(),
      eventHandler
    )

  /** Creates a controller with an explicitly supplied dice provider. */
  @targetName("applyWithDice")
  def apply(initialState: State, dice: Dice)(using
      undoHistoryFactory: UndoHistory.Factory,
      eventHandler: EventHandler
  ): Controller =
    impl.GameController(
      initialState,
      dice,
      undoHistoryFactory(),
      eventHandler
    )

  /** Creates a controller with an explicitly supplied command history. */
  def apply(initialState: State, undoManager: UndoHistory)(using
      dice: Dice,
      eventHandler: EventHandler
  ): Controller =
    impl.GameController(initialState, dice, undoManager, eventHandler)

  /** Creates a controller with explicit dice and history dependencies, using a
    * context-provided event handler.
    */
  @targetName("applyWithUndoHistoryAndEventHandler")
  def apply(
      initialState: State,
      dice: Dice,
      undo: UndoHistory
  )(using eventHandler: EventHandler): Controller =
    impl.GameController(initialState, dice, undo, eventHandler)

  /** Creates a controller with all dependencies supplied explicitly. */
  def apply(
      initialState: State,
      dice: Dice,
      undo: UndoHistory,
      eventHandler: EventHandler
  ): Controller =
    impl.GameController(initialState, dice, undo, eventHandler)
