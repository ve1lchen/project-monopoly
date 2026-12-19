package view

trait Lifecycle:
  def start(): Unit
  def stop(): Unit

trait GameUI extends Lifecycle

trait PlayerSelection extends Lifecycle

type ManagedLifecycle   = impl.ManagedLifecycle
type CompositeLifecycle = impl.CompositeLifecycle

object CompositeLifecycle:
  def apply(components: Seq[Lifecycle]): CompositeLifecycle =
    impl.CompositeLifecycle(components)
