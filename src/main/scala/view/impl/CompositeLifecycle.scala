package view.impl

import view.Lifecycle

final private[view] class CompositeLifecycle(
    components: Seq[Lifecycle]
) extends view.ManagedLifecycle:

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
      try component.stop()
      catch
        case error: Throwable =>
          failure match
            case Some(original) =>
              original.addSuppressed(error)

            case None =>
              failure = Some(error)

    if originalError.isEmpty then failure.foreach(throw _)
