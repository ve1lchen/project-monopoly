package view

trait Lifecycle:
  def start(): Unit
  def stop(): Unit

abstract class ManagedLifecycle extends Lifecycle:

  private var started = false

  protected def doStart(): Unit
  protected def doStop(): Unit

  final override def start(): Unit = synchronized:
    if !started then
      doStart()
      started = true

  final override def stop(): Unit = synchronized:
    if started then
      started = false
      doStop()

final class CompositeLifecycle(
                                components: Seq[Lifecycle]
                              ) extends ManagedLifecycle:

  private var active = Vector.empty[Lifecycle]

  override protected def doStart(): Unit =
    try
      components.foreach: component =>
        component.start()
        active :+= component

    catch
      case error: Throwable =>
        stopComponents(Some(error))
        throw error

  override protected def doStop(): Unit =
    stopComponents(None)

  private def stopComponents(
                              originalError: Option[Throwable]
                            ): Unit =
    val componentsToStop = active.reverse
    active = Vector.empty

    var failure = originalError

    componentsToStop.foreach: component =>
      try
        component.stop()
      catch
        case error: Throwable =>
          failure match
            case Some(original) =>
              original.addSuppressed(error)

            case None =>
              failure = Some(error)

    if originalError.isEmpty then
      failure.foreach(throw _)

trait ApplicationUI extends Lifecycle

trait GameUI extends ApplicationUI

trait PlayerSelection extends ApplicationUI
