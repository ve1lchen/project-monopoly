package controller

import model.State

case class ViewState(
    gameState: State,
    canUndo: Boolean,
    canRedo: Boolean
)
