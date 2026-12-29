package model.events.impl

import model.board.{Field, MoneyField, RentField}
import model.events.EventHandler
import model.economy.{RentContext, RentFunctions}
import model.state.State

private[events] class MoneyHandler extends EventHandler:

  override def handle(
      event: Field,
      state: State
  ): Option[State] =

    event match
      case field: RentField[?] =>
        Some(handleRent(field, state))

      case field: MoneyField =>
        Some(handleMoney(field, state))

      case _ =>
        None

  private def handleRent(
      field: RentField[?],
      state: State
  ): State =
    val visitor = state.getCurrentPlayer

    state.getCurrentFieldOwner match
      case Some(owner) if owner.id != visitor.id =>
        val context       = state.getRentContext(owner.id)
        val rentFunctions = RentFunctions(state)

        field.money(context, rentFunctions) match
          case Some(amount) if amount < 0 =>
            state.transferMoney(visitor.id, owner.id, -amount)

          case _ =>
            state

      case _ =>
        state

  private def handleMoney(
      field: MoneyField,
      state: State
  ): State =
    val player        = state.getCurrentPlayer
    val rentFunctions = RentFunctions(state)

    field.money(RentContext(), rentFunctions) match
      case Some(amount) if amount > 0 =>
        state.creditPlayer(player.id, amount)

      case Some(amount) if amount < 0 =>
        state.debitPlayer(player.id, -amount)

      case _ =>
        state
