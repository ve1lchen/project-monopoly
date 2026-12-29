package controller.viewstate.impl

import controller.viewstate.{ViewGameState, ViewState}

private[viewstate] case class ViewStateSnapshot(
    gameState: ViewGameState,
    canUndo: Boolean,
    canRedo: Boolean
) extends ViewState
