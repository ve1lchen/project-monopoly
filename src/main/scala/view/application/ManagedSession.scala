package view.application

import view.Lifecycle
import scala.collection.mutable

private[view] abstract class ManagedSession[C <: Lifecycle, S](
                                                  initialState: S,
                                                  runningState: S,
                                                  stoppedState: S,
                                                  isTerminalState: S => Boolean
                                                ):

  require(isTerminalState(stoppedState),
    "The stopped state must be terminal")

  private val components =
    mutable.LinkedHashSet.empty[C]

  private var status: S = initialState

  final def attach(component: C): Unit =
    val shouldStart = synchronized {
      if isTerminalState(status) ||
        !components.add(component)
      then false
      else status == runningState
    }

    if shouldStart then component.start()

  final def detach(component: C): Unit =
    val removed = synchronized {
      components.remove(component)
    }

    if removed then component.stop()

  final def start(): Unit =
    val toStart = synchronized {
      if status == initialState then
        status = runningState
        components.toVector
      else
        Vector.empty
    }

    toStart.foreach(_.start())

  final def stop(): Unit =
    terminateAs(stoppedState).foreach: current =>
      current.foreach(_.stop())

  protected final def terminateAs(
                                   terminalState: S
                                 ): Option[Vector[C]] =
    require(isTerminalState(terminalState),
      "The target state must be terminal")

    synchronized {
      if isTerminalState(status) then
        None
      else
        status = terminalState

        val current = components.toVector
        components.clear()

        Some(current)
    }

  final def isRunning: Boolean =
    synchronized {
      status == runningState
    }

  final def isTerminal: Boolean =
    synchronized {
      isTerminalState(status)
    }

  protected final def isInState(state: S): Boolean =
    synchronized {
      status == state
    }
