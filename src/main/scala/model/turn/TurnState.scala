package model.turn

import model.state.State
import model.events.EventHandler

trait TurnState:
  def roll(
      state: State,
      diceRoll: (Int, Int)
  )(using eventHandler: EventHandler): Option[State]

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
