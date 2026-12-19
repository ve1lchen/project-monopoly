package controller.impl

import controller.ViewState
import model.state.State

private[controller] case class ViewStateSnapshot(
    gameState: State,
    canUndo: Boolean,
    canRedo: Boolean
) extends ViewState
