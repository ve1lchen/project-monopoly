package model.economy

import model.state.State

/** Ownership information required for the rent calculations.
  *
  * Contains the number of stations and utilities owned by a particular player.
  *
  * Defaults to an empty ownership context.
  */
case class RentContext(
    ownedStationsCount: Int = 0,
    ownedUtilitiesCount: Int = 0
)

/** Provides ownership contexts derived from the game state. */
object RentContext:

  /** Derives rent contexts indexed by player identifier.
    *
    * Only station and utility ownership contributes to the resulting contexts.
    */
  private[model] def createMap(state: State): Map[Int, RentContext] =
    impl.RentContextCalculator.createMap(state)

/** Provides additional data required by rent strategies without exposing the
  * complete game state.
  */
trait RentFunctions:

  /** Returns the development level used for street rent. */
  def developmentLevel: DevelopmentLevel

  /** Returns the dice total used for utility rent. */
  def diceRoll: Int
