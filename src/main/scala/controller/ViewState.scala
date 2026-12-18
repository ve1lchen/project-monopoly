package controller

import model.state.State

trait ViewState:
  def gameState: State
  def canUndo: Boolean
  def canRedo: Boolean

private[controller] object ViewState:
  def apply(
      gameState: State,
      canUndo: Boolean,
      canRedo: Boolean
  ): ViewState =
    impl.ViewStateSnapshot(gameState, canUndo, canRedo)
