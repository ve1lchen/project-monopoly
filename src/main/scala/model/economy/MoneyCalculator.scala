package model.economy

import model.state.State

case class RentContext(
    ownedStationsCount: Int = 0,
    ownedUtilitiesCount: Int = 0
)

object RentContext:
  private[model] def createMap(state: State): Map[Int, RentContext] =
    impl.RentContextCalculator.createMap(state)

trait RentFunctions:
  def developmentLevel: DevelopmentLevel
  def diceRoll: Int

object RentFunctions:
  def apply(state: State): RentFunctions =
    new impl.DefaultRentFunctions(state)
