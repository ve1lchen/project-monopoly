package model.state

import model.board.{Board, Field, StandardBoard}
import model.data.{Player, ResultStatus}
import model.economy.{DevelopmentLevel, RentContext}
import model.events.EventHandler
import model.turn.TurnState
import model.turn.AwaitingRollState

trait State:
  def players: Vector[Player]
  def currentPlayerIndex: Int
  def isGameOver: Boolean
  def propertyMap: Map[Int, Int]
  def levels: Map[Int, DevelopmentLevel]
  def board: Board
  def lastRoll: Option[(Int, (Int, Int))]
  def turnState: TurnState

  private[model] def getRentContext(playerId: Int): RentContext
  private[model] def checkGameOver: State
  private[model] def nextTurn(isDouble: Boolean): State
  private[model] def undoNextTurn(isDouble: Boolean): State
  private[model] def movePlayer(
      rolled: (Int, Int)
  )(using eventHandler: EventHandler): State
  private[model] def undoMovePlayer(diceRoll: (Int, Int)): State
  private[model] def buyProperty(
      playerIndex: Int = currentPlayerIndex,
      fieldId: Int = getCurrentPlayer.position
  ): Either[ResultStatus, State]
  private[model] def updatePropertyMap(fieldId: Int, playerId: Int): State
  private[model] def removePropertyMap(fieldId: Int): State
  def getCurrentPlayer: Player
  def getCurrentField(player: Player = getCurrentPlayer): Field
  private[model] def getCurrentLevel(
      player: Player = getCurrentPlayer
  ): Option[DevelopmentLevel]
  def getCurrentFieldOwner: Option[Player]
  def canBuy: Boolean
  def canRoll: Boolean
  def canEnd: Boolean
  private[model] def updatePlayer(player: Player): State
  private[model] def creditPlayer(playerId: Int, amount: Int): State
  private[model] def debitPlayer(playerId: Int, amount: Int): State
  private[model] def transferMoney(fromId: Int, toId: Int, amount: Int): State
  private[model] def bankruptPlayer(
      playerId: Int,
      creditorId: Option[Int]
  ): State

object State:
  type Factory = (
      Vector[Player],
      Int,
      Boolean,
      Map[Int, Int],
      Map[Int, DevelopmentLevel],
      Board,
      Option[(Int, (Int, Int))],
      TurnState
  ) => State

  val defaultTurnState: TurnState = AwaitingRollState

  def apply(
      players: Vector[Player],
      currentPlayerIndex: Int = 0,
      isGameOver: Boolean = false,
      propertyMap: Map[Int, Int] = Map.empty,
      levels: Map[Int, DevelopmentLevel] = Map.empty,
      board: Board = StandardBoard,
      lastRoll: Option[(Int, (Int, Int))] = None,
      turnState: TurnState = AwaitingRollState
  ): State =
    impl.GameState(
      players,
      currentPlayerIndex,
      isGameOver,
      propertyMap,
      levels,
      board,
      lastRoll,
      turnState
    )
