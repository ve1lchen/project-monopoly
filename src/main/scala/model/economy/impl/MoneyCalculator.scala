package model.economy.impl

import model.board.MoneyField
import model.economy.{RentContext, RentFunctions, DevelopmentLevel}

/** Function-backed implementation of rent calculation data.
  *
  * Evaluates the supplied functions whenever development or dice information is
  * requested.
  *
  * @param getLevel
  *   supplies the relevant development level
  * @param rollDice
  *   supplies the dice total used for calculation
  */
private[model] case class DefaultRentFunctions(
    getLevel: () => DevelopmentLevel,
    rollDice: () => Int
) extends RentFunctions:

  override def developmentLevel: DevelopmentLevel =
    getLevel()

  override def diceRoll: Int =
    rollDice()

private[model] case class MoneyCalculator(rentFunctions: RentFunctions):
  def calculateMoney(
      field: MoneyField,
      context: RentContext
  ): Option[Int] =
    field.money(context, rentFunctions)
