package view

import controller.GameController
import model.GameState

import scala.collection.mutable

final class GameSession(initialState: GameState):

  private enum SessionStatus:
    case Created, Running, Stopped

  val controller: GameController = GameController(initialState)

  private val interfaces =
    mutable.LinkedHashSet.empty[GameUI]

  private var status = SessionStatus.Created

  def attach(ui: GameUI): Unit =
    val shouldStart = synchronized {
      if status == SessionStatus.Stopped ||
        !interfaces.add(ui)
      then false
      else status == SessionStatus.Running
    }

    if shouldStart then ui.start()

  def detach(ui: GameUI): Unit =
    val removed = synchronized {
      interfaces.remove(ui)
    }

    if removed then ui.stop()

  def start(): Unit =
    val toStart = synchronized {
      status match
        case SessionStatus.Created =>
          status = SessionStatus.Running
          interfaces.toVector

        case SessionStatus.Running | SessionStatus.Stopped =>
          Vector.empty
    }

    toStart.foreach(_.start())

  def stop(): Unit =
    val toStop = synchronized {
      status match
        case SessionStatus.Created | SessionStatus.Running =>
          status = SessionStatus.Stopped

          val current = interfaces.toVector
          interfaces.clear()

          current

        case SessionStatus.Stopped =>
          Vector.empty
    }

    toStop.foreach(_.stop())

  def isRunning: Boolean = synchronized {
    status == SessionStatus.Running
  }

  def isStopped: Boolean = synchronized {
    status == SessionStatus.Stopped
  }
