package model.state

import model.board.{Board, Field, StandardBoard}
import model.data.{Player, ResultStatus}
import model.economy.{DevelopmentLevel, RentContext}
import model.events.EventHandler
import model.turn.TurnState
import model.turn.AwaitingRollState

/** Contract representing an immutable game state.
  *
  * Exposes game data and queries to external components while restricting state
  * transitions to the model package.
  *
  * State transitions return updated states instead of modifying the existing
  * state.
  */
trait State:
  def players: Vector[Player]

  /** Index of the active player in the players vector. */
  def currentPlayerIndex: Int
  def isGameOver: Boolean

  /** Maps field identifiers to their owning player identifiers. */
  def propertyMap: Map[Int, Int]

  /** Maps field identifiers to their development levels. */
  def levels: Map[Int, DevelopmentLevel]
  def board: Board

  /** The most recent dice roll, containing the rolling player's index and the
    * two dice values.
    */
  def lastRoll: Option[(Int, (Int, Int))]
  def turnState: TurnState

  /** Returns the rent calculation context for a player. */
  private[model] def getRentContext(playerId: Int): RentContext

  /** Updates the game-over status according to the remaining players. */
  private[model] def checkGameOver: State

  /** Advances the turn, accounting for doubles and bankrupt players. */
  private[model] def nextTurn(isDouble: Boolean): State

  /** Reverses the turn transition without restoring a full snapshot. */
  private[model] def undoNextTurn(isDouble: Boolean): State

  /** Moves the active player and processes movement-related events using the
    * context-provided event handler.
    *
    * @param rolled
    *   the two dice values
    * @param eventHandler
    *   the handler responsible for board events
    * @return
    *   the resulting game state
    */
  private[model] def movePlayer(
      rolled: (Int, Int)
  )(using eventHandler: EventHandler): State

  /** Reverses player movement without restoring monetary effects or a complete
    * game state snapshot.
    */

  private[model] def undoMovePlayer(diceRoll: (Int, Int)): State

  /** Attempts to purchase field for the specified player.
    *
    * @param playerIndex
    *   index of the purchasing player
    * @param fieldId
    *   identifier of the field to purchase
    * @return
    *   the updated state on success, or a failure status
    */
  private[model] def buyProperty(
      playerIndex: Int = currentPlayerIndex,
      fieldId: Int = getCurrentPlayer.position
  ): Either[ResultStatus, State]

  /** Assigns ownership of a field to a player. */
  private[model] def updatePropertyMap(fieldId: Int, playerId: Int): State

  /** Removes the ownership entry for a field. */
  private[model] def removePropertyMap(fieldId: Int): State

  def getCurrentPlayer: Player
  def getCurrentField(player: Player = getCurrentPlayer): Field

  /** Returns the development level of the player's current field if one has
    * been recorded.
    */
  private[model] def getCurrentLevel(
      player: Player = getCurrentPlayer
  ): Option[DevelopmentLevel]

  /** Returns the owner of the active player's current field if an associated
    * player exists.
    */
  def getCurrentFieldOwner: Option[Player]

  /** Indicates whether the active player can afford and purchase the currently
    * occupied unowned property.
    */
  def canBuy: Boolean

  /** Indicates whether the current turn phase is awaiting a roll. */
  def canRoll: Boolean

  /** Indicates whether the current turn phase is awaiting an action. */
  def canEnd: Boolean

  /** Replaces a player record by its identifier. */
  private[model] def updatePlayer(player: Player): State

  /** Credits a non-negative amount to a player. */
  private[model] def creditPlayer(playerId: Int, amount: Int): State

  /** Debits a non-negative amount from a player, declaring bankruptcy if the
    * player cannot cover the payment.
    */
  private[model] def debitPlayer(playerId: Int, amount: Int): State

  /** Transfers money between players and handles bankruptcy if the sender
    * cannot cover the requested amount
    */
  private[model] def transferMoney(fromId: Int, toId: Int, amount: Int): State

  /** Declares a player bankrupt and redistributes or releases their properties
    * depending on whether a creditor is specified.
    */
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
