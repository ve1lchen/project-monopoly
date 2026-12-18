package view.application.impl

import controller.Controller
import view.GameUI

private enum GameSessionStatus:
  case Created, Running, Stopped

final private[application] class GameSession(val controller: Controller)
    extends ManagedSession[GameUI, GameSessionStatus](
      GameSessionStatus.Created,
      GameSessionStatus.Running,
      GameSessionStatus.Stopped,
      _ == GameSessionStatus.Stopped
    ):

  def isStopped: Boolean =
    isInState(GameSessionStatus.Stopped)
