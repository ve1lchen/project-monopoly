package model.dice.impl

import model.dice.Dice

private[dice] class RandomDice extends Dice:
  def roll: (Int, Int) =
    (scala.util.Random.between(1, 7), scala.util.Random.between(1, 7))
