package model.dice.impl

import model.dice.Dice

/** Random dice provider that generates two values between 1 and 6 inclusive on
  * each roll.
  */
private[dice] class RandomDice extends Dice:
  def roll: (Int, Int) =
    (scala.util.Random.between(1, 7), scala.util.Random.between(1, 7))
