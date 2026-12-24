package model.turn

import model.state.State
import model.events.EventHandler

/** Represents a phase of a player's turn.
  *
  * Implements the State Pattern by defining which turn operations are permitted
  * in the current phase.
  *
  * Permitted operations return an updated game state, while rejected operations
  * return None.
  */
trait TurnState:

  /** Attempts to perform a dice roll in the current phase.
    *
    * @param state
    *   the current game state
    * @param diceRoll
    *   the two dice values
    * @param eventHandler
    *   the handler for movement-related events
    * @return
    *   the resulting state, or None if rolling is rejected
    */
  def roll(
      state: State,
      diceRoll: (Int, Int)
  )(using eventHandler: EventHandler): Option[State]

  /** Attempts to complete the current player's turn.
    *
    * @return
    *   the resulting state, or None if ending is rejected
    */
  def endTurn(
      state: State
  ): Option[State]

  /** Legacy inverse operation for reversing a turn translation */
  def undoEndTurn(
      state: State
  ): Option[State]

  /** Legacy inverse operation for reversing player movement.
    */
  def undoRoll(
      state: State,
      diceRoll: (Int, Int)
  ): Option[State]
