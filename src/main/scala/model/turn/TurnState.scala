package model.turn

import model.state.State

trait TurnState:
  def roll(
      state: State,
      diceRoll: (Int, Int)
  ): Option[State]

  def endTurn(
      state: State
  ): Option[State]

  def undoEndTurn(
      state: State
  ): Option[State]

  def undoRoll(
      state: State,
      diceRoll: (Int, Int)
  ): Option[State]
