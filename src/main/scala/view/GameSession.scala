package view

import controller.GameController
import model.GameState

private enum GameSessionStatus:
  case Created, Running, Stopped

final class GameSession(initialState: GameState)
  extends ManagedSession[GameUI, GameSessionStatus](
    GameSessionStatus.Created,
    GameSessionStatus.Running,
    GameSessionStatus.Stopped,
    _ == GameSessionStatus.Stopped
  ):

  val controller: GameController =
    GameController(initialState)

  def isStopped: Boolean =
    isInState(GameSessionStatus.Stopped)
