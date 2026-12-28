package model.economy

import DevelopmentLevel.*

/** Rent schedule for the six development levels of a street.
  *
  * All rent amounts must be non-negative and must not decrease as the
  * development level increaces.
  *
  * @throws scala.IllegalArgumentException
  *   if the rent schedule violates these constraints
  */
case class RentStructure(
    baseRent: Int,
    oneHouse: Int,
    twoHouses: Int,
    threeHouses: Int,
    fourHouses: Int,
    hotel: Int
):
  require(
    Seq(baseRent, oneHouse, twoHouses, threeHouses, fourHouses, hotel)
      .forall(_ >= 0),
    "Rent needs to be at least 0 or higher."
  )
  require(
    baseRent <= oneHouse && oneHouse <= twoHouses
      && twoHouses <= threeHouses && threeHouses <= fourHouses
      && fourHouses <= hotel,
    "The rent needs to increase."
  )

/** Represents the possible development levels of a street, ranging from an
  * undeveloped property to a hotel.
  */
enum DevelopmentLevel:
  case Undeveloped, OneHouse, TwoHouses, ThreeHouses, FourHouses, Hotel

/** Strategy for calculating rent independently of payment execution and game
  * state modification.
  */
trait RentStrategy:

  /** Calculates rent using the supplied ownership context and additional
    * calculation data.
    *
    * @param context
    *   ownership information about the property owner
    * @param rentFunctions
    *   provides development and dice information
    * @return
    *   the calculated rent, or None if no applicable rent entry exists
    */
  def calculateRent(
      context: RentContext,
      rentFunctions: RentFunctions
  ): Option[Int]

/** Calculates street rent based on the development level of the occupied
  * property.
  *
  * Ownership counts do not affect this calculation.
  */
case class StreetRentStrategy(rentTable: RentStructure) extends RentStrategy:
  override def calculateRent(
      context: RentContext,
      rentFunctions: RentFunctions
  ): Option[Int] =
    Some(rentFunctions.developmentLevel match
      case Undeveloped => rentTable.baseRent
      case OneHouse    => rentTable.oneHouse
      case TwoHouses   => rentTable.twoHouses
      case ThreeHouses => rentTable.threeHouses
      case FourHouses  => rentTable.fourHouses
      case Hotel       => rentTable.hotel)

/** Calculates station rent based on the number of stations owned by property
  * owner.
  *
  * Returns None if the ownership count has no corresponding entry in the rent
  * table.
  *
  * @param rentTable
  *   non-empty table indexed by ownership count minus one
  */
case class StationRentStrategy(
    rentTable: Vector[Int] = Vector(25, 50, 100, 200)
) extends RentStrategy:
  require(rentTable.nonEmpty, "The rentTable cannot be empty.")

  override def calculateRent(
      context: RentContext,
      rentFunctions: RentFunctions
  ): Option[Int] =
    rentTable.lift(context.ownedStationsCount - 1)

/** Calculates utility rent by multiplying the dice total by a factor determined
  * by the owner's utility count.
  *
  * Returns None if no corresponding multiplier exists.
  *
  * @param rentTable
  *   multipliers indexed by ownership count minus one
  */
case class UtilityRentStrategy(rentTable: Vector[Int] = Vector(4, 10))
    extends RentStrategy:

  /** @throws scala.IllegalArgumentException if the dice total is negative */
  override def calculateRent(
      context: RentContext,
      rentFunctions: RentFunctions
  ): Option[Int] =
    val roll = rentFunctions.diceRoll

    require(roll >= 0, "A dice roll must be at least 0.")

    rentTable.lift(context.ownedUtilitiesCount - 1).map(_ * roll)
