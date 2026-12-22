package model.state.impl

import model.board.*
import model.data.*
import model.data.ResultStatus.*
import model.economy.*
import model.events.EventHandler
import model.state.State
import model.turn.*

/** Immutable implementation of the game state.
  *
  * Implements game rules, movement, property ownership, financial transactions,
  * and bankruptcy handling.
  *
  * State transitions produce updated snapshots through copy(), preserving
  * previous states for undo and redo operations.
  */
case class GameState(
    players: Vector[Player],
    currentPlayerIndex: Int = 0,
    isGameOver: Boolean = false,
    propertyMap: Map[Int, Int] = Map.empty,         // FieldId: PlayerID
    levels: Map[Int, DevelopmentLevel] = Map.empty, // FieldId, Level
    board: Board = StandardBoard,
    lastRoll: Option[(Int, (Int, Int))] = None, // Player index, dice values
    turnState: TurnState = AwaitingRollState
) extends State:

  /** Lazily computes rent contexts from the current state.
    *
    * Each game state snapshot maintains its own derived context, avoiding the
    * need to update rent data separately.
    */
  private lazy val rentContexts: Map[Int, RentContext] =
    RentContext.createMap(this)

  private[model] def getRentContext(playerId: Int): RentContext =
    rentContexts.getOrElse(playerId, RentContext())

  /** Marks the game as over when at most one non-bankrupt player remains.
    */
  private[model] def checkGameOver: State =
    copy(
      isGameOver = players.count(!_.isBankrupt) <= 1
    )

  /** Selects the next eligible player in cyclic order.
    *
    * A double allows a non-bankrupt player to take another turn. Otherwise,
    * bankrupt players are skipped. Completed games remain unchanged.
    *
    * @param isDouble
    *   whether both dice have the same value
    * @return
    *   the resulting state
    */
  private[model] def nextTurn(isDouble: Boolean): State =
    if isGameOver then this
    else
      val nextIndex =
        if isDouble && !getCurrentPlayer.isBankrupt then currentPlayerIndex
        else
          (1 to players.length)
            .map(offset => (currentPlayerIndex + offset) % players.length)
            .find(index => !players(index).isBankrupt)
            .getOrElse(currentPlayerIndex)

      copy(
        currentPlayerIndex = nextIndex,
        turnState = AwaitingRollState
      )

  private[model] def undoNextTurn(isDouble: Boolean): State =
    val prevIndex = if isDouble then currentPlayerIndex
    else (currentPlayerIndex - 1 + players.length) % players.length
    copy(currentPlayerIndex = prevIndex, turnState = AwaitingActionState)

  /** Moves the current player and processes collected board events.
    *
    * Creates an intermediate state with the updated position, records the dice
    * roll, and enters the action phase. Events are then applied sequentially to
    * that state.
    *
    * Unhandled events leave the accumulated state unchanged.
    *
    * @param rolled
    *   the two dice values
    * @param eventHandler
    *   the event processing strategy
    * @return
    *   the state after movement and event processing
    */
  private[model] def movePlayer(
      rolled: (Int, Int)
  )(using eventHandler: EventHandler): State =
    val currentPlayer = players(currentPlayerIndex)
    val sumRoll       = rolled._2 + rolled._1

    val oldPosition = currentPlayer.position
    val newPosition = board.relativePosition(oldPosition + sumRoll)

    val events = board.getEvents(oldPosition, sumRoll)

    val updatedPlayers = players.updated(
      currentPlayerIndex,
      currentPlayer.changePosition(newPosition)
    )
    val movedState: State = copy(
      players = updatedPlayers,
      lastRoll = Some(currentPlayerIndex, rolled),
      turnState = AwaitingActionState
    )

    events.foldLeft(movedState) { (state, event) =>
      eventHandler.handle(event, state).getOrElse(state)
    }

  private[model] def undoMovePlayer(diceRoll: (Int, Int)): State =
    val oldPosition = board.relativePosition(
      players(currentPlayerIndex).position - diceRoll._1 - diceRoll._2
    )
    val updatedPlayers = players.updated(
      currentPlayerIndex,
      players(currentPlayerIndex).changePosition(oldPosition)
    )
    copy(
      players = updatedPlayers,
      turnState = AwaitingRollState
    )

  /** Validates and performs a property purchase.
    *
    * A successful purchase deducts the price from the player's balance and
    * assigns ownership of the field to that player. Failed purchases leave the
    * original state unchanged.
    *
    * The supplied player index and field index must be valid.
    *
    * @return
    *   the updated state on success, or a failure status
    */
  private[model] def buyProperty(
      playerIndex: Int,
      fieldId: Int
  ): Either[ResultStatus, State] =

    val player = players(playerIndex)

    if isGameOver then Left(GameOver)
    else if player.isBankrupt then Left(PlayerBankrupt)
    else
      propertyMap.get(fieldId) match
        case Some(ownerId) if ownerId == player.id =>
          Left(OwnerIsYou)

        case Some(_) =>
          Left(AlreadyOwned)

        case None =>
          board.fields(fieldId) match
            case property: PropertyField =>
              if player.money < property.price then Left(InsufficientFunds)
              else
                val updatedPlayers = players.updated(
                  playerIndex,
                  player.pay(property.price)
                )

                Right(
                  copy(players = updatedPlayers)
                    .updatePropertyMap(fieldId, player.id)
                )

            case _ =>
              Left(NotPurchasable)

  private[model] def updatePropertyMap(fieldId: Int, playerId: Int): State =
    val updatedMap = propertyMap + (fieldId -> playerId)
    copy(propertyMap = updatedMap)

  private[model] def removePropertyMap(fieldId: Int): State =
    val updatedMap = propertyMap - fieldId
    copy(propertyMap = updatedMap)

  def getCurrentPlayer: Player =
    players(currentPlayerIndex)

  def getCurrentField(player: Player): Field =
    board.get(player.position)

  private[model] def getCurrentLevel(
      player: Player
  ): Option[DevelopmentLevel] =
    levels.get(player.position)

  def getCurrentFieldOwner: Option[Player] =
    propertyMap
      .get(getCurrentPlayer.position)
      .flatMap: id =>
        players.find(_.id == id)

  def canBuy: Boolean =
    val player = getCurrentPlayer

    !isGameOver &&
    !player.isBankrupt &&
    getCurrentFieldOwner.isEmpty &&
    (getCurrentField() match
      case property: PropertyField =>
        player.money >= property.price
      case _ =>
        false)

  def canRoll: Boolean = turnState == AwaitingRollState
  def canEnd: Boolean  = turnState == AwaitingActionState

  private[model] def updatePlayer(player: Player): State =
    copy(
      players = players.map: current =>
        if current.id == player.id then player
        else current
    )

  private[model] def creditPlayer(playerId: Int, amount: Int): State =
    require(amount >= 0)

    players.find(_.id == playerId) match
      case Some(player) => updatePlayer(player.receive(amount))
      case None         => this

  /** Collects a payment without a player creditor.
    *
    * Insufficient funds result in bankruptcy. Unknown or bankrupt players are
    * ignored.
    *
    * @throws IllegalArgumentException
    *   if the amount is negative
    */
  private[model] def debitPlayer(playerId: Int, amount: Int): State =
    require(amount >= 0)

    players.find(_.id == playerId) match
      case Some(player) if !player.isBankrupt =>
        if player.money >= amount then updatePlayer(player.pay(amount))
        else bankruptPlayer(playerId)

      case _ => this

  /** Transfers money between two non-bankrupt players.
    *
    * If the sender cannot cover the full payment, the receiver gets the
    * sender's remaining non-negative balance and becomes the creditor in the
    * bankruptcy process.
    *
    * Self-transfers and transfers involving unknown or bankrupt players leave
    * the state unchanged.
    *
    * @throws IllegalArgumentException
    *   if the amount is negative
    */
  private[model] def transferMoney(
      fromId: Int,
      toId: Int,
      amount: Int
  ): State =
    require(amount >= 0)

    if fromId == toId then this
    else
      (players.find(_.id == fromId), players.find(_.id == toId)) match

        case (Some(sender), Some(receiver))
            if !sender.isBankrupt && !receiver.isBankrupt =>

          if sender.money >= amount then
            updatePlayer(sender.pay(amount))
              .updatePlayer(receiver.receive(amount))
          else
            updatePlayer(receiver.receive(sender.money.max(0)))
              .bankruptPlayer(fromId, Some(toId))

        case _ => this

  /** Processes bankruptcy and redistributes the player's assets.
    *
    * If a creditor is specified, property ownership is transferred to the
    * creditor and development levels are preserved.
    *
    * Otherwise, properties become unowned and their development levels are
    * removed.
    *
    * The bankrupt player's balance is set to zero, and the game-over condition
    * is re-evaluated.
    *
    * Unknown player identifiers leave the state unchanged.
    */
  private[model] def bankruptPlayer(
      playerId: Int,
      creditorId: Option[Int] = None
  ): State =
    players.find(_.id == playerId) match
      case Some(player) =>
        val ownedFields = propertyMap.collect:
          case (fieldId, ownerId) if ownerId == playerId =>
            fieldId

        val updatedProperties = creditorId match
          case Some(creditor) =>
            propertyMap.map:
              case (fieldId, ownerId) =>
                fieldId -> (
                  if ownerId == playerId then creditor
                  else ownerId
                )

          case None =>
            propertyMap.filterNot:
              case (_, ownerId) => ownerId == playerId

        val updatedLevels = creditorId match
          case Some(_) => levels
          case None    => levels -- ownedFields

        copy(
          players = players.map: current =>
            if current.id == player.id then
              Player(
                name = player.name,
                money = 0,
                position = player.position,
                inJail = player.inJail,
                onVacation = player.onVacation,
                id = player.id,
                isBankrupt = true
              )
            else current,
          propertyMap = updatedProperties,
          levels = updatedLevels
        ).checkGameOver

      case None => this
