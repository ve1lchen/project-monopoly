package model

import model.ResultStatus.*
import model.events.EventHandlerChain

case class GameState(
    players: Vector[Player],
    currentPlayerIndex: Int = 0,
    isGameOver: Boolean = false,
    propertyMap: Map[Int, Int] = Map.empty,         // FieldId: PlayerID
    levels: Map[Int, DevelopmentLevel] = Map.empty, // FieldId, Level
    board: Board = StandardBoard,
    lastRoll: Option[(Int, (Int, Int))] = None, // PlayerID, rolled
    turnState: TurnState = AwaitingRollState
):

  private lazy val rentContexts: Map[Int, RentContext] =
    RentContext.createMap(this)

  def getRentContext(playerId: Int): RentContext =
    rentContexts.getOrElse(playerId, RentContext())

  /** The game is over if there`s only 1 not bankrupted player left
    */
  def checkGameOver: GameState =
    copy(
      isGameOver = players.count(!_.isBankrupt) <= 1
    )

  /** Changes to the next Player and changes turnState = AwaitingRollState
    * @param isDouble
    *   both dice have the same number
    */
  def nextTurn(isDouble: Boolean): GameState =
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

  def undoNextTurn(isDouble: Boolean): GameState =
    val prevIndex = if isDouble then currentPlayerIndex
    else (currentPlayerIndex - 1 + players.length) % players.length
    copy(currentPlayerIndex = prevIndex, turnState = AwaitingActionState)

  /** Changes player`s position and sets turnState = AwaitingActionState
    * @param rolled
    *   the dice roll
    */
  def movePlayer(rolled: (Int, Int)): GameState =
    val currentPlayer = players(currentPlayerIndex)
    val sumRoll       = rolled._2 + rolled._1

    val oldPosition = currentPlayer.position
    val newPosition = board.relativePosition(oldPosition + sumRoll)

    val events = board.getEvents(oldPosition, sumRoll)

    val updatedPlayers = players.updated(
      currentPlayerIndex,
      currentPlayer.changePosition(newPosition)
    )
    val movedState = copy(
      players = updatedPlayers,
      lastRoll = Some(currentPlayerIndex, rolled),
      turnState = AwaitingActionState
    )

    events.foldLeft(movedState) { (state, event) =>
      EventHandlerChain.handle(event, state).getOrElse(state)
    }

  def undoMovePlayer(diceRoll: (Int, Int)): GameState =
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
  
  def buyProperty(
                   playerIndex: Int = currentPlayerIndex,
                   fieldId: Int = getCurrentPlayer.position
                 ): Either[ResultStatus, GameState] =

    val player = players(playerIndex)

    if isGameOver then
      Left(GameOver)
    else if player.isBankrupt then
      Left(PlayerBankrupt)
    else
      propertyMap.get(fieldId) match
        case Some(ownerId) if ownerId == player.id =>
          Left(OwnerIsYou)

        case Some(_) =>
          Left(AlreadyOwned)

        case None =>
          board.fields(fieldId) match
            case property: PropertyField =>
              if player.money < property.price then
                Left(InsufficientFunds)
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

  /** Adds a new field:player relation to the map
    * @param fieldId
    *   the id of the field
    * @param playerId
    *   the id of the player
    */
  def updatePropertyMap(fieldId: Int, playerId: Int): GameState =
    val updatedMap = propertyMap + (fieldId -> playerId)
    copy(propertyMap = updatedMap)

  def removePropertyMap(fieldId: Int): GameState =
    val updatedMap = propertyMap - fieldId
    copy(propertyMap = updatedMap)

  def getCurrentPlayer: Player =
    players(currentPlayerIndex)

  def getCurrentField(player: Player = getCurrentPlayer): Field =
    board.get(player.position)

  def getCurrentLevel(
      player: Player = getCurrentPlayer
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
          false
        )
  
  def canRoll: Boolean = turnState == AwaitingRollState
  def canEnd: Boolean = turnState == AwaitingActionState

  def updatePlayer(player: Player): GameState =
    copy(
      players = players.map: current =>
        if current.id == player.id then player
        else current
    )

  def creditPlayer(playerId: Int, amount: Int): GameState =
    require(amount >= 0)

    players.find(_.id == playerId) match
      case Some(player) => updatePlayer(player.receive(amount))
      case None         => this

  def debitPlayer(playerId: Int, amount: Int): GameState =
    require(amount >= 0)

    players.find(_.id == playerId) match
      case Some(player) if !player.isBankrupt =>
        if player.money >= amount then updatePlayer(player.pay(amount))
        else bankruptPlayer(playerId)

      case _ => this

  def transferMoney(
      fromId: Int,
      toId: Int,
      amount: Int
  ): GameState =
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

  def bankruptPlayer(
      playerId: Int,
      creditorId: Option[Int] = None
  ): GameState =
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

        updatePlayer(
          player.copy(
            money = 0,
            isBankrupt = true
          )
        ).copy(
          propertyMap = updatedProperties,
          levels = updatedLevels
        ).checkGameOver

      case None => this
