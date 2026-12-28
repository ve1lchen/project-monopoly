package controller.impl

import controller.{Controller, Observable}
import controller.viewstate.ViewState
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

private[controller] case class GameController(
    protected val initialState: State,
    override val dice: Dice,
    protected val undoManager: UndoHistory,
    eventHandler: EventHandler
) extends Controller
    with Observable:

  private var state: State = initialState

  /** Returns the current game state. */
  override def getState: State =
    synchronized:
      state

  override def isGameOver: Boolean =
    synchronized:
      state.isGameOver

  private def updateState(newState: State): Unit =
    state = newState
    notifyObservers()

  /** Executes a command and refreshes all registered observers. Synchronization
    * prevents concurrent GUI and TUI actions.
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

  /** Undoes the latest permitted command. */
  override def undo(): Unit = synchronized:
    undoManager.undoStep().foreach(updateState)

  override def canUndo: Boolean = synchronized:
    undoManager.canUndo

  /** Restores the most recently undone command. */
  override def redo(): Unit = synchronized:
    undoManager.redoStep().foreach(updateState)

  override def canRedo: Boolean = synchronized:
    undoManager.canRedo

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
