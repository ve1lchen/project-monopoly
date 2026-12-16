package controller

import model.state.State

trait ViewState:
  def gameState: State
  def canUndo: Boolean
  def canRedo: Boolean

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
