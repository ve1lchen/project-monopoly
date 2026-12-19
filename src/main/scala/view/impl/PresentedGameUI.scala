package view.impl

import view.{CompositeLifecycle, GameUI, Lifecycle, ManagedLifecycle}

abstract private[view] class PresentedGameUI(
    protected val presenter: GamePresenter
) extends ManagedLifecycle,
      GameUI:

  protected def frontendLifecycle: Lifecycle

  private lazy val lifecycle = CompositeLifecycle(
    Seq(presenter, frontendLifecycle)
  )

  final override protected def doStart(): Unit =
    lifecycle.start()

  final override protected def doStop(): Unit =
    lifecycle.stop()
