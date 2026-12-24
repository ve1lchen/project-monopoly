package model.turn

import model.state.State
import model.turn.TurnState
import model.events.EventHandler

/** Turn phase in which the active player is expected to roll.
  *
  * Rejects attempts to end the turn before rolling. Rolling is also rejected
  * when the game is over or the active player is bankrupt.
  *
  * A permitted roll delegates movement and event processing to the game state.
  */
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

/** Turn phase entered after rolling the dice.
  *
  * Prevents repeated rolls during the same turn. Ending the turn delegates
  * player selection to the game state, taking the previous dice result into
  * account.
  */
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
