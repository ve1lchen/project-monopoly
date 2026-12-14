package controller

import model.GameState

case class ViewState(
                      gameState: GameState,
                      canUndo: Boolean,
                      canRedo: Boolean
                    )