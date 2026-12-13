package view

import model.Player

import scala.collection.mutable

final class PlayerSelectionSession(
                                    onSelected: Vector[Player] => Unit
                                  ):

  private enum SelectionStatus:
    case Created, Running, Completed, Stopped

  private val selections =
    mutable.LinkedHashSet.empty[PlayerSelection]

  private var status = SelectionStatus.Created

  def attach(selection: PlayerSelection): Unit =
    val shouldStart = synchronized {
      if status == SelectionStatus.Completed ||
        status == SelectionStatus.Stopped ||
        !selections.add(selection)
      then false
      else status == SelectionStatus.Running
    }

    if shouldStart then selection.start()

  def detach(selection: PlayerSelection): Unit =
    val removed = synchronized {
      selections.remove(selection)
    }

    if removed then selection.stop()

  def submit(players: Vector[Player]): Unit =
    val toStop = synchronized {
      status match
        case SelectionStatus.Created | SelectionStatus.Running =>
          status = SelectionStatus.Completed

          val current = selections.toVector
          selections.clear()

          Some(current)

        case SelectionStatus.Completed | SelectionStatus.Stopped =>
          None
    }

    toStop.foreach { current =>
      current.foreach(_.stop())
      onSelected(players)
    }

  def start(): Unit =
    val toStart = synchronized {
      status match
        case SelectionStatus.Created =>
          status = SelectionStatus.Running
          selections.toVector

        case SelectionStatus.Running |
             SelectionStatus.Completed |
             SelectionStatus.Stopped =>
          Vector.empty
    }

    toStart.foreach(_.start())

  def stop(): Unit =
    val toStop = synchronized {
      status match
        case SelectionStatus.Created | SelectionStatus.Running =>
          status = SelectionStatus.Stopped

          val current = selections.toVector
          selections.clear()

          current

        case SelectionStatus.Completed | SelectionStatus.Stopped =>
          Vector.empty
    }

    toStop.foreach(_.stop())

  def isRunning: Boolean = synchronized {
    status == SelectionStatus.Running
  }

  def isCompleted: Boolean = synchronized {
    status == SelectionStatus.Completed
  }

  def isStopped: Boolean = synchronized {
    status == SelectionStatus.Stopped
  }
  