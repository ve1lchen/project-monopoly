package controller

import controller.viewstate.ViewState
import model.data.ResultStatus
import model.dice.Dice
import model.events.EventHandler
import model.state.State
import model.undo.UndoHistory
import scala.annotation.targetName

trait Controller extends Observable:
  def dice: Dice
  def getState: State
  def isGameOver: Boolean
  def rollDice(): Unit
  def endTurn(): Unit
  def buyProperty(): ResultStatus
  def buyPropertyFeedback(): Option[String] =
    PurchaseFeedback.message(buyProperty())
  def undo(): Unit
  def canUndo: Boolean
  def redo(): Unit
  def canRedo: Boolean
  def getViewState: ViewState

object Controller:
  type Factory = (State, Dice, UndoHistory, EventHandler) => Controller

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

  def apply(initialState: State, undoManager: UndoHistory)(using
      dice: Dice,
      eventHandler: EventHandler
  ): Controller =
    impl.GameController(initialState, dice, undoManager, eventHandler)

  @targetName("applyWithUndoHistoryAndEventHandler")
  def apply(
      initialState: State,
      dice: Dice,
      undo: UndoHistory
  )(using eventHandler: EventHandler): Controller =
    impl.GameController(initialState, dice, undo, eventHandler)

  def apply(
      initialState: State,
      dice: Dice,
      undo: UndoHistory,
      eventHandler: EventHandler
  ): Controller =
    impl.GameController(initialState, dice, undo, eventHandler)

object PurchaseFeedback:
  import model.data.ResultStatus.*

  def message(status: ResultStatus): Option[String] =
    status match
      case Success           => None
      case NotPurchasable    => Some("This space cannot be purchased.")
      case OwnerIsYou        => Some("You already own this property.")
      case AlreadyOwned      => Some("Another player owns this property.")
      case InsufficientFunds => Some("Not enough money to buy this property.")
      case PlayerBankrupt    => Some("Bankrupt players cannot buy property.")
      case GameOver => Some("The game is over; no property can be purchased.")
