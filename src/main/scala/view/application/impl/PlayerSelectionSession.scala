package view.application.impl

import controller.setup.SelectedPlayersHandle
import view.PlayerSelection

private enum SelectionSessionStatus:
  case Created, Running, Completed, Stopped

final private[application] class PlayerSelectionSession(
    onSelected: SelectedPlayersHandle => Unit
) extends ManagedSession[PlayerSelection, SelectionSessionStatus](
      SelectionSessionStatus.Created,
      SelectionSessionStatus.Running,
      SelectionSessionStatus.Stopped,
      {
        case SelectionSessionStatus.Completed |
            SelectionSessionStatus.Stopped =>
          true
        case _ => false
      }
    ):

  def submit(players: SelectedPlayersHandle): Unit =
    terminateAs(SelectionSessionStatus.Completed)
      .foreach: current =>
        current.foreach(_.stop())
        onSelected(players)

  def isCompleted: Boolean =
    isInState(SelectionSessionStatus.Completed)

  def isStopped: Boolean =
    isInState(SelectionSessionStatus.Stopped)
