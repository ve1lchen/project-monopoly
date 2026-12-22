package model.economy.impl

import model.board.MoneyField
import model.economy.{RentContext, RentFunctions, DevelopmentLevel}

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
