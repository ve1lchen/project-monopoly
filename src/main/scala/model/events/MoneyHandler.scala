package model.events

import model.*

class MoneyHandler extends EventHandler:

  override def handle(
                       event: Field,
                       gameState: GameState
                     ): Option[GameState] =

    event match
      case field: RentField[?] =>
        Some(handleRent(field, gameState))

      case field: MoneyField =>
        Some(handleMoney(field, gameState))

      case _ =>
        None

  private def handleRent(
                          field: RentField[?],
                          state: GameState
                        ): GameState =
    val visitor = state.getCurrentPlayer

    state.getCurrentFieldOwner match
      case Some(owner) if owner.id != visitor.id =>
        val calculator = createCalculator(state)
        val context    = state.getRentContext(owner.id)

        calculator.calculateMoney(field, context) match
          case Some(amount) if amount < 0 =>
            state.transferMoney(visitor.id, owner.id, -amount)

          case _ =>
            state

      case _ =>
        state

  private def handleMoney(
                           field: MoneyField,
                           state: GameState
                         ): GameState =
    val player     = state.getCurrentPlayer
    val calculator = createCalculator(state)

    calculator.calculateMoney(field, RentContext()) match
      case Some(amount) if amount > 0 =>
        state.creditPlayer(player.id, amount)

      case Some(amount) if amount < 0 =>
        state.debitPlayer(player.id, -amount)

      case _ =>
        state

  private def createCalculator(
                                state: GameState
                              ): MoneyCalculator =
    MoneyCalculator(
      DefaultRentFunctions(
        () =>
          state
            .getCurrentLevel()
            .getOrElse(DevelopmentLevel.Undeveloped),
        () =>
          state.lastRoll
            .map { case (_, (first, second)) => first + second }
            .getOrElse(0)
      )
    )
