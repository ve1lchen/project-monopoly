package controller.impl

import controller.{Controller, Observable, ViewState}
import model.command.{
  BuyPropertyCommand,
  EndTurnCommand,
  GameCommand,
  RollDiceCommand
}
import model.data.ResultStatus
import model.dice.Dice
import model.events.EventHandler
import model.state.State
import model.undo.UndoHistory
import scala.annotation.targetName

/** Default implementation of the controller interface.
  *
  * Coordinates command execution, immutable state transitions, command history,
  * and observer notifications.
  *
  * Synchronizes state access and command execution to support concurrent
  * interaction through the GUI and TUI.
  */
private[controller] case class GameController(
    protected val initialState: State,
    override val dice: Dice,
    protected val undoManager: UndoHistory,
    eventHandler: EventHandler
) extends Controller
    with Observable:

  private var state: State = initialState

  override def getState: State =
    synchronized:
      state

  /** Replaces the current state and notifies registered observers.
    *
    * Must be called while holding the controller monitor.
    */
  private def updateState(newState: State): Unit =
    state = newState
    notifyObservers()

  /** Executes a command through the command history.
    *
    * Applies the resulting state and notifies observers only when the history
    * returns a successful state transition.
    *
    * @param command
    *   the command to execute
    * @return
    *   the updated state, or None if no change occurred
    */
  private def executeCommand(
      command: GameCommand
  ): Option[State] = synchronized:
    undoManager
      .doStep(command, state)
      .map: newState =>
        state = newState
        notifyObservers()
        newState

  override def rollDice(): Unit =
    executeCommand(RollDiceCommand(dice, eventHandler))

  override def endTurn(): Unit =
    executeCommand(EndTurnCommand())

  override def buyProperty(): ResultStatus =
    val command = BuyPropertyCommand()
    executeCommand(command)
    command.getResult

  override def undo(): Unit = synchronized:
    undoManager.undoStep().foreach(updateState)

  override def canUndo: Boolean = synchronized:
    undoManager.canUndo

  override def redo(): Unit = synchronized:
    undoManager.redoStep().foreach(updateState)

  override def canRedo: Boolean = synchronized:
    undoManager.canRedo

  /** Captures the game state and history availability under the same monitor to
    * provide a consistent rendering snapshot.
    */
  override def getViewState: ViewState = synchronized:
    ViewState(
      gameState = state,
      canUndo = undoManager.canUndo,
      canRedo = undoManager.canRedo
    )

private[controller] object GameController:
  def apply(initialState: State)(using
      dice: Dice,
      undoHistoryFactory: UndoHistory.Factory,
      eventHandler: EventHandler
  ): GameController =
    new GameController(
      initialState,
      dice,
      undoHistoryFactory(),
      eventHandler
    )

  @targetName("applyWithDice")
  def apply(initialState: State, dice: Dice)(using
      undoHistoryFactory: UndoHistory.Factory,
      eventHandler: EventHandler
  ): GameController =
    new GameController(
      initialState,
      dice,
      undoHistoryFactory(),
      eventHandler
    )
