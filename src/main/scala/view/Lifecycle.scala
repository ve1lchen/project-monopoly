package view

trait Lifecycle:
  def start(): Unit
  def stop(): Unit

trait GameUI extends Lifecycle

trait PlayerSelection extends Lifecycle

abstract private[view] class ManagedLifecycle extends Lifecycle:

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

object CompositeLifecycle:
  def apply(components: Seq[Lifecycle]): Lifecycle =
    impl.CompositeLifecycle(components)
