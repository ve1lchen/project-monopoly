package view

private[view] abstract class PresentedGameUI(
                                protected val presenter: GamePresenter
                              ) extends ManagedLifecycle, GameUI:

  protected def frontendLifecycle: Lifecycle

  private lazy val lifecycle = CompositeLifecycle(
    Seq(presenter, frontendLifecycle)
  )

  override protected final def doStart(): Unit =
    lifecycle.start()

  override protected final def doStop(): Unit =
    lifecycle.stop()
