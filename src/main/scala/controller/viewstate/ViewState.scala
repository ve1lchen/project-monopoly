package controller.viewstate

import model.board.{ChanceField, PropertyField, TaxField}
import model.data.Player
import model.state.State

trait ViewState:
  def gameState: ViewGameState
  def canUndo: Boolean
  def canRedo: Boolean

final case class ViewPlayer(id: Int, name: String, money: Int, position: Int)

enum ViewFieldKind:
  case Property, Chance, Tax, Other

final case class ViewField(
    name: String,
    kind: ViewFieldKind,
    price: Option[Int]
)

final case class ViewBoard(fields: Vector[ViewField])

final case class ViewGameState(
    players: Vector[ViewPlayer],
    currentPlayerIndex: Int,
    propertyMap: Map[Int, Int],
    board: ViewBoard,
    lastRoll: Option[(Int, (Int, Int))],
    canRoll: Boolean,
    canBuy: Boolean,
    canEnd: Boolean,
    currentFieldOwner: Option[ViewPlayer]
):
  def getCurrentPlayer: ViewPlayer = players(currentPlayerIndex)

  def getCurrentField(player: ViewPlayer = getCurrentPlayer): ViewField =
    board.fields(player.position)

  def getCurrentFieldOwner: Option[ViewPlayer] = currentFieldOwner

private[controller] object ViewState:
  def apply(
      gameState: State,
      canUndo: Boolean,
      canRedo: Boolean
  ): ViewState =
    impl.ViewStateSnapshot(
      viewGameState(gameState),
      canUndo,
      canRedo
    )

  private def viewGameState(state: State): ViewGameState =
    val fields = state.board.fields.map:
      case property: PropertyField =>
        ViewField(property.name, ViewFieldKind.Property, Some(property.price))
      case ChanceField =>
        ViewField(ChanceField.name, ViewFieldKind.Chance, None)
      case tax: TaxField => ViewField(tax.name, ViewFieldKind.Tax, None)
      case field         => ViewField(field.name, ViewFieldKind.Other, None)

    ViewGameState(
      players = state.players.map(viewPlayer),
      currentPlayerIndex = state.currentPlayerIndex,
      propertyMap = state.propertyMap,
      board = ViewBoard(fields),
      lastRoll = state.lastRoll,
      canRoll = state.canRoll,
      canBuy = state.canBuy,
      canEnd = state.canEnd,
      currentFieldOwner = state.getCurrentFieldOwner.map(viewPlayer)
    )

  private def viewPlayer(player: Player): ViewPlayer =
    ViewPlayer(player.id, player.name, player.money, player.position)
