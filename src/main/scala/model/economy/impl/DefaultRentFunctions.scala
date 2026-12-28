package model.economy.impl

import model.economy.{DevelopmentLevel, RentFunctions}
import model.state.State

private[economy] class DefaultRentFunctions(state: State) extends RentFunctions:
  override def developmentLevel: DevelopmentLevel =
    state
      .getCurrentLevel()
      .getOrElse(DevelopmentLevel.Undeveloped)

  override def diceRoll: Int =
    state.lastRoll
      .map { case (_, (first, second)) => first + second }
      .getOrElse(0)
