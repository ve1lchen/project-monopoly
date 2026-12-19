package model.turn

import model.state.State
import model.turn.TurnState
import model.events.EventHandler

private[model] object AwaitingRollState extends TurnState:

  override def roll(
      state: State,
      diceRoll: (Int, Int)
  )(using eventHandler: EventHandler): Option[State] =
    if state.isGameOver || state.getCurrentPlayer.isBankrupt then None
    else Some(state.movePlayer(diceRoll))

  override def undoRoll(
      state: State,
      diceRoll: (Int, Int)
  ): Option[State] =
    None

  override def endTurn(
      state: State
  ): Option[State] =
    None

  override def undoEndTurn(
      state: State
  ): Option[State] =
    val isDouble = state.lastRoll.exists { case (_, (a, b)) =>
      a == b
    }

    Some(state.undoNextTurn(isDouble))

private[model] object AwaitingActionState extends TurnState:

  override def roll(
      state: State,
      diceRoll: (Int, Int)
  )(using eventHandler: EventHandler): Option[State] =
    None

  override def undoRoll(
      state: State,
      diceRoll: (Int, Int)
  ): Option[State] =
    Some(state.undoMovePlayer(diceRoll))

  override def endTurn(
      state: State
  ): Option[State] =
    if state.isGameOver then None
    else
      val isDouble = state.lastRoll.exists { case (_, (a, b)) =>
        a == b
      }

      Some(state.nextTurn(isDouble))

  override def undoEndTurn(
      state: State
  ): Option[State] =
    None
