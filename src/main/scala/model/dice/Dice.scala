package model.dice

import model.dice.impl.RandomDice

/** Abstraction for getting pairs of dice values.
  *
  * Allows random and deterministic dice providers to be used interchangeably by
  * the game components.
  */
trait Dice:

  /** Returns the values of the two dice. */
  def roll: (Int, Int)

/** Factory for creating dice providers. */
object Dice:
  type Factory = () => Dice

  def apply(): Dice =
    RandomDice()

/** Deterministic dice provider primarily intended for testing.
  *
  * Returns the configured values on every roll until they are explicitly
  * replaced.
  *
  * @param initValues
  *   the initial dice values
  */
class FixedDice(initValues: (Int, Int)) extends Dice:
  private var values = initValues

  /** Replaces the values returned by subsequent rolls.
    *
    * @throws scala.IllegalArgumentException
    *   if either value is outside the range from 1 to 6
    */
  def setValues(newValues: (Int, Int)): Unit =
    require(newValues._1 >= 1 && newValues._1 <= 6)
    require(newValues._2 >= 1 && newValues._2 <= 6)

    values = newValues

  def roll: (Int, Int) =
    values
