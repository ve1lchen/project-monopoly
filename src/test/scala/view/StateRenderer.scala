package view
import model.GameState

trait StateRenderer:

  def render(state: GameState): Unit
