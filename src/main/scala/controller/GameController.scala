package controller

import model.*
import model.command.{BuyPropertyCommand, EndTurnCommand, GameCommand, RollDiceCommand}

trait Controller(initialState: GameState) extends Observable:

  private var state: GameState = initialState

  protected val undoManager: UndoManager

  val dice: Dice = RandomDice()

  protected val board: Board = state.board

  /** Returns the current game state. */
  def getState: GameState =
    synchronized:
      state

  private def updateState(newState: GameState): Unit =
    state = newState
    notifyObservers()

  /** Executes a command and refreshes all registered observers. Synchronization
   * prevents concurrent GUI and TUI actions.
   */
  private def executeCommand(
                              command: GameCommand
                            ): Option[GameState] = synchronized:
    undoManager.doStep(command, state).map: newState =>
      state = newState
      notifyObservers()
      newState

  def rollDice(): Unit =
    executeCommand(RollDiceCommand(dice))

  def endTurn(): Unit =
    executeCommand(EndTurnCommand())

  def buyProperty(): ResultStatus =
    val command = BuyPropertyCommand()
    executeCommand(command)
    command.getResult

  /** Undoes the latest permitted command. */
  def undo(): Unit = synchronized:
    undoManager.undoStep().foreach(updateState)

  def canUndo: Boolean = synchronized:
    undoManager.canUndo

  /** Restores the most recently undone command. */
  def redo(): Unit = synchronized:
    undoManager.redoStep().foreach(updateState)

  def canRedo: Boolean = synchronized:
    undoManager.canRedo

  def getViewState: ViewState = synchronized:
    ViewState(
      gameState = state,
      canUndo = undoManager.canUndo,
      canRedo = undoManager.canRedo
    )


case class GameController(
                           protected val initialState: GameState,
                           override val dice: Dice = RandomDice(),
                           protected val undoManager: UndoManager = UndoManager()
                         ) extends Controller(initialState)
