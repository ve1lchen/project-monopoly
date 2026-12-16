package model.economy

import model.board.{MoneyField, StationField, UtilityField}
import model.state.State

case class RentContext(
    ownedStationsCount: Int = 0,
    ownedUtilitiesCount: Int = 0
)

object RentContext:
  private[model] def createMap(state: State): Map[Int, RentContext] =
    state.propertyMap.foldLeft(Map.empty[Int, RentContext]):
      case (acc, (fieldId, playerId)) =>
        val current = acc.getOrElse(playerId, RentContext())

        state.board.get(fieldId) match
          case _: StationField =>
            acc.updated(
              playerId,
              current.copy(
                ownedStationsCount = current.ownedStationsCount + 1
              )
            )

          case _: UtilityField =>
            acc.updated(
              playerId,
              current.copy(
                ownedUtilitiesCount = current.ownedUtilitiesCount + 1
              )
            )

          case _ => acc

trait RentFunctions:
  def developmentLevel: DevelopmentLevel
  def diceRoll: Int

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
