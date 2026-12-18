package controller

import model.state.State

/** Read-only snapshot of the information required by UI renderers.
  *
  * Combines the current game state with command history availability so that
  * game content and action controls can be rendered consistently.
  */
trait ViewState:
  def gameState: State
  def canUndo: Boolean
  def canRedo: Boolean

/** Internal factory for creating view state snapshots. */
private[controller] object ViewState:
  private case class Snapshot(
      gameState: State,
      canUndo: Boolean,
      canRedo: Boolean
  ) extends ViewState

  def apply(
      gameState: State,
      canUndo: Boolean,
      canRedo: Boolean
  ): ViewState =
    Snapshot(gameState, canUndo, canRedo)
