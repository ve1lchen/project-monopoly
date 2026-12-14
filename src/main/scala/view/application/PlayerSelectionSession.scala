package view.application

import model.Player
import view.PlayerSelection

private enum SelectionSessionStatus:
  case Created, Running, Completed, Stopped

private[view] final class PlayerSelectionSession(
                                    onSelected: Vector[Player] => Unit
                                  ) extends ManagedSession[PlayerSelection, SelectionSessionStatus](
  SelectionSessionStatus.Created,
  SelectionSessionStatus.Running,
  SelectionSessionStatus.Stopped,
  {
    case SelectionSessionStatus.Completed |
         SelectionSessionStatus.Stopped => true
    case _ => false
  }
):

  def submit(players: Vector[Player]): Unit =
    terminateAs(SelectionSessionStatus.Completed)
      .foreach: current =>
        current.foreach(_.stop())
        onSelected(players)

  def isCompleted: Boolean =
    isInState(SelectionSessionStatus.Completed)

  def isStopped: Boolean =
    isInState(SelectionSessionStatus.Stopped)
